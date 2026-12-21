# 编译 JinkraFireworks。-Lobby 是大厅目录（借用其中的 libraries），-Jdk 可省略。
param(
  [string]$Lobby = "$PSScriptRoot\..\slatt\servers\lobby",
  [string]$Jdk
)
$ErrorActionPreference = 'Stop'
if (-not $Jdk) {
  $Jdk = @(
    (Get-ChildItem 'C:\Program Files\Eclipse Adoptium' -Directory -ErrorAction SilentlyContinue | Where-Object Name -match '^jdk-25' | Select-Object -First 1 -ExpandProperty FullName),
    "$PSScriptRoot\..\openjdk-26"
  ) | Where-Object { $_ -and (Test-Path "$_\bin\javac.exe") } | Select-Object -First 1
}
if (-not $Jdk) { throw '找不到 JDK 25 或 26，请用 -Jdk 指定' }
$jars = Get-ChildItem "$Lobby\libraries" -Recurse -Filter *.jar | Where-Object {
  $_.FullName -match '\\(leaf-api|net\\kyori|gson\\2\.13|guava\\guava|joml|annotations|jspecify)\b' }
$cp = $jars.FullName -join ';'
$out = Join-Path $env:TEMP "jinkrafireworks-build-$PID"
$dist = "$PSScriptRoot\dist"
New-Item -ItemType Directory "$out\loader", "$out\core", $dist -Force | Out-Null
function Compile([string]$name, [string]$classpath) {
  $src = (Get-ChildItem "$PSScriptRoot\$name\src" -Recurse -Filter *.java).FullName
  # 参数写进文件，避免命令行过长；javac 参数文件里反斜杠要写成斜杠
  $options = @('--release', '21', '-proc:none', '-encoding', 'UTF-8', '-Xlint:deprecation', '-cp', "`"$($classpath -replace '\\', '/')`"", '-d', "`"$("$out\$name" -replace '\\', '/')`"") + ($src | ForEach-Object { "`"$($_ -replace '\\', '/')`"" })
  [IO.File]::WriteAllLines("$out\$name.txt", $options, [Text.UTF8Encoding]::new($false))
  & "$Jdk\bin\javac.exe" '-J-Dstderr.encoding=UTF-8' '-J-Dstdout.encoding=UTF-8' "@$out\$name.txt"
  if ($LASTEXITCODE -ne 0) { throw "javac 失败：$name" }
}
try {
  Compile loader $cp
  Compile core "$cp;$out\loader"
  Copy-Item "$PSScriptRoot\core\resources\*" "$out\core"
  & "$Jdk\bin\jar.exe" --create --file "$dist\core.jar" -C "$out\core" .
  if ($LASTEXITCODE -ne 0) { throw 'jar 失败' }
  Copy-Item "$PSScriptRoot\loader\plugin.yml", "$dist\core.jar" "$out\loader"
  & "$Jdk\bin\jar.exe" --create --file "$dist\JinkraFireworks.jar" -C "$out\loader" .
  if ($LASTEXITCODE -ne 0) { throw 'jar 失败' }
} finally {
  Remove-Item $out -Recurse -Force
}
"已生成 $dist\JinkraFireworks.jar 和 core.jar"
