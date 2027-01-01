#!/usr/bin/env python3
"""生成 README 用的 SVG，只用标准库。改文字或配色后运行：python3 images/ui/build.py"""
import math
from html import escape
from pathlib import Path

HERE = Path(__file__).parent
FONT = {
    'zh-CN': "'Segoe UI','PingFang SC','Microsoft YaHei','Noto Sans CJK SC',sans-serif",
    'zh-TW': "'Segoe UI','PingFang TC','Microsoft JhengHei','Noto Sans CJK TC',sans-serif",
    'ja': "'Segoe UI','Hiragino Sans','Yu Gothic UI','Meiryo','Noto Sans CJK JP',sans-serif",
    'en': "'Segoe UI',-apple-system,'Helvetica Neue','Noto Sans',Arial,sans-serif",
}
GOLD, GOOD, MAIN, ON_MAIN = '#ffc53d', '#4fc79a', '#ffc53d', '#2a1a00'
THEME = {
    'dark': dict(ink='#f4f3fb', soft='#a8abc8', acc='#ffc53d', top='#1b1f3b', left='#121530', right='#0c0f24', line='#343a66', off=('#454b78', '#2f3459', '#232745'), wire='#7079b8', dot='#ffe9b0'),
    'light': dict(ink='#1c1f3a', soft='#5a5f80', acc='#a86400', top='#f0f0fb', left='#d6d8ee', right='#c0c3e0', line='#cbcee8', off=('#d5d8ec', '#b9bdd9', '#a3a8c9'), wire='#8087c4', dot='#a86400'),
}
TONE = {'gold': ('#ffe08a', '#f5b62e', '#c98a12'), 'red': ('#ffb0a8', '#ee5f57', '#b93a38'), 'cyan': ('#b5f2f4', '#45c8d2', '#228f9c'), 'violet': ('#dcc6ff', '#9a6df0', '#6d45bd'), 'white': ('#ffffff', '#dfe2f2', '#b9bdd9'), 'wood': ('#d9a066', '#a8713c', '#7d5028')}
ICON = {
    'download': 'M12 4v11M7.5 10.5 12 15l4.5-4.5M4 20h16', 'start': 'M7 4.5v15l12-7.5z',
    'manual': 'M5 4h10l4 4v12H5zM9 11h6M9 15h6', 'issue': 'M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM12 7.5v5.5M12 16.4v.1',
    'commands': 'M4 5h16v14H4zM7.5 9.5 10 12l-2.5 2.5M12.5 15h4', 'speed': 'M4 17a8 8 0 1 1 16 0M12 17l4-6', 'how': 'M9 4h6v5H9zM3 15h6v5H3zM15 15h6v5h-6zM12 9v3M6 15v-3h12v3',
    'update': 'M20 11a8 8 0 1 0-1.5 6M20 5v6h-6', 'faq': 'M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM9.5 9.5a2.5 2.5 0 1 1 3.6 2.2c-.8.4-1.1.9-1.1 1.8M12 16.6v.1',
    'copyright': 'M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM14.8 9.6a3.6 3.6 0 1 0 0 4.8', 'chat': 'M4 5h16v11H11l-4 4v-4H4zM8 10.5h8', 'moon': 'M19 14.5A7.5 7.5 0 0 1 9.5 5a7.5 7.5 0 1 0 9.5 9.5z',
}
SCENES, GROUPS = ['editor', 'text', 'place', 'exact', 'crowd', 'light'], ['steps', 'timing', 'crowd']
BTN, NAV, ARCH = ['download', 'start', 'manual', 'issue'], ['commands', 'speed', 'how', 'update', 'faq', 'copyright'], ['gold', 'cyan', 'gold', 'red', 'violet', 'gold']
CSS_MORE = ('.b{animation:b 5s ease-out infinite backwards}@keyframes b{0%{transform:scale(.06);opacity:0}4%{opacity:1}26%{transform:scale(1);opacity:1}62%{transform:scale(1.04) translateY(2px);opacity:1}80%{transform:scale(1.07) translateY(7px);opacity:0}100%{transform:scale(1.07);opacity:0}}'
            '.t{animation:t 5s ease-in infinite backwards}@keyframes t{0%,82%{stroke-dashoffset:100;opacity:0}84%{opacity:1}99%{stroke-dashoffset:0;opacity:1}100%{stroke-dashoffset:0;opacity:0}}'
            '.s{animation:s 6s linear infinite}@keyframes s{from{transform:translate(-34px,-17px)}to{transform:translate(62px,31px)}}')
DEFS = ('<linearGradient id="b" x2=".6" y2="1"><stop stop-color="#070918"/><stop offset=".6" stop-color="#11153a"/><stop offset="1" stop-color="#2a1f4e"/></linearGradient>'
        '<radialGradient id="g" cx=".74" cy=".36" r=".42"><stop stop-color="#ffb640" stop-opacity=".3"/><stop offset="1" stop-color="#ffb640" stop-opacity="0"/></radialGradient>')

T = {
 'zh-CN': dict(name='JinkraFireworks', size=46, sub='Minecraft 烟花秀插件', slogan=('拖动时间线，', '编排一场烟花秀。'), foot='Paper 1.21.11  ·  Java 21  ·  不依赖其他插件',
    cards=[('在网页上编排', '把烟花弹拖到时间线上，', '浏览器里实时预览'), ('烟花写字', '文字和 LOGO 图片，', '都能在天上炸开'), ('在游戏里选点', '范围框跟着准星走，', '左键确认，右键旋转'), ('整点炸开', '第一发可以对准零点爆炸，', '到点自动燃放'), ('观众也能放', '点左键或发祝福，', '放出带自己名字的烟花'), ('不拖累服务器', '限制数量和带宽，', '服务器变慢时自动减少点缀')],
    steps=[('放进 plugins', '下载 jar，', '重启一次服务器'), ('选一块空地', '输入 /jfw place demo，', '左键确认'), ('放给大家看', '输入 /jfw play demo，', '或者定好时间')],
    timing=[('对准爆炸时刻', '按北京时间，', '第一发准点炸开'), ('重启接着放', '晚 60 秒以内，', '从对应进度继续'), ('自动入夜', '开场前滑到午夜，', '放完时间继续走')],
    crowd=[('点左键放烟花', '看向哪片夜空，', '就在哪里炸开'), ('聊天发祝福', '说出祝福词，', '开一朵带名字的烟花'), ('点名', '在场的人逐个上天，', '不用操作')],
    btn=('下载最新版', '快速开始', '使用说明', '反馈问题'), nav=('命令', '性能', '工作方式', '更新', '常见问题', '版权'),
    arch=('网页编辑器', '拖动编排', '演出文件', 'JSON · 相对坐标', '选点', '位置和朝向', '定时', '倒计时和播报', '互动', '观众放烟花', '燃放', '限量 · 自动降级', '玩家客户端', '渲染爆炸')),
 'zh-TW': dict(name='JinkraFireworks', size=46, sub='Minecraft 煙火秀外掛', slogan=('拖曳時間軸，', '編排一場煙火秀。'), foot='Paper 1.21.11  ·  Java 21  ·  不依賴其他外掛',
    cards=[('在網頁上編排', '把煙火彈拖到時間軸上，', '瀏覽器裡即時預覽'), ('煙火寫字', '文字和 LOGO 圖片，', '都能在天上炸開'), ('在遊戲裡選點', '範圍框跟著準星走，', '左鍵確認，右鍵旋轉'), ('整點炸開', '第一發可以對準零點爆炸，', '時間到自動施放'), ('觀眾也能放', '點左鍵或發祝福，', '放出帶自己名字的煙火'), ('不拖累伺服器', '限制數量和頻寬，', '伺服器變慢時自動減少點綴')],
    steps=[('放進 plugins', '下載 jar，', '重新啟動一次伺服器'), ('選一塊空地', '輸入 /jfw place demo，', '左鍵確認'), ('放給大家看', '輸入 /jfw play demo，', '或者排好時間')],
    timing=[('對準爆炸時刻', '按北京時間，', '第一發準點炸開'), ('重啟接著放', '晚 60 秒以內，', '從對應進度繼續'), ('自動入夜', '開場前滑到午夜，', '放完時間繼續走')],
    crowd=[('點左鍵放煙火', '看向哪片夜空，', '就在哪裡炸開'), ('聊天發祝福', '說出祝福詞，', '開一朵帶名字的煙火'), ('點名', '在場的人逐個上天，', '不用操作')],
    btn=('下載最新版', '快速開始', '使用說明', '回報問題'), nav=('指令', '效能', '運作方式', '更新', '常見問題', '版權'),
    arch=('網頁編輯器', '拖曳編排', '演出檔', 'JSON · 相對座標', '選點', '位置和朝向', '定時', '倒數和播報', '互動', '觀眾放煙火', '施放', '限量 · 自動降級', '玩家用戶端', '渲染爆炸')),
 'en': dict(name='JinkraFireworks', size=42, sub='Firework shows for Minecraft servers', slogan=('Drag a timeline.', 'Put on a firework show.'), foot='Paper 1.21.11  ·  Java 21  ·  no other plugins needed',
    cards=[('Build shows in a browser', 'Drag shells onto a timeline', 'and preview them live'), ('Write in the sky', 'Turn words and logo images', 'into fireworks'), ('Place it in the game', 'The outline follows your crosshair.', 'Left-click sets it, right-click turns it'), ('Right on the hour', 'Time the first burst to midnight', 'and let it start by itself'), ('The crowd joins in', 'Click or send a wish to launch', 'a firework with your name on it'), ('Easy on the server', 'Caps rockets and bandwidth, and', 'trims extras when the server slows')],
    steps=[('Drop it in plugins', 'Download the jar and', 'restart the server once'), ('Pick an open spot', 'Run /jfw place demo', 'and left-click'), ('Start the show', 'Run /jfw play demo', 'or set a time')],
    timing=[('Timed to the burst', 'The first shell bursts on', 'the second, Beijing time'), ('Survives a restart', 'Up to 60 seconds late, it', 'picks up at the right point'), ('Night falls', 'The sky slides to midnight,', 'then time moves on')],
    crowd=[('Click to launch', 'Look at the sky and click.', 'It bursts right there'), ('Send a wish', 'Say a wish word in chat', 'for a firework with your name'), ('Roll call', 'Everyone present goes up', 'one by one')],
    btn=('Download', 'Quick start', 'Manual', 'Get help'), nav=('Commands', 'Performance', 'How it works', 'Updating', 'FAQ', 'Copyright'),
    arch=('Web editor', 'drag and drop', 'Show file', 'JSON · relative positions', 'Placement', 'spot and direction', 'Schedule', 'countdown and chat', 'Crowd', 'players’ fireworks', 'Launch', 'limits · auto trim', 'Game client', 'draws the bursts')),
 'ja': dict(name='JinkraFireworks', size=42, sub='Minecraft の花火ショープラグイン', slogan=('タイムラインに並べて、', '花火ショーを作ろう。'), foot='Paper 1.21.11  ·  Java 21  ·  ほかのプラグインは不要',
    cards=[('ブラウザーで編成', '花火玉をタイムラインに並べ、', 'その場でプレビュー'), ('空に文字を描く', '文字もロゴ画像も、', '花火にして打ち上げ'), ('ゲーム内で場所を選ぶ', '枠が照準についてくる。', '左クリックで決定、右で回転'), ('時刻ぴったりに開く', '最初の一発を 0 時ちょうどに。', '時間になれば自動で開始'), ('観客も参加', 'クリックやお祝いの言葉で、', '自分の名前入りの花火を'), ('サーバーに優しい', '発数と帯域に上限。', '重くなると飾りを自動で減らす')],
    steps=[('plugins に入れる', 'jar をダウンロードし、', 'サーバーを一度再起動'), ('空き地を選ぶ', '/jfw place demo を実行し、', '左クリックで決定'), ('みんなに見せる', '/jfw play demo を実行、', 'または時刻を予約')],
    timing=[('開く瞬間に合わせる', '北京時間で、最初の一発が', 'ちょうどに開く'), ('再起動しても続きから', '60 秒以内の遅れなら、', '進んだ位置から再開'), ('自動で夜になる', '開演前に真夜中へ。', '終わると時間が進む')],
    crowd=[('左クリックで打ち上げ', '夜空を見てクリック。', 'その場所で開く'), ('チャットでお祝い', 'お祝いの言葉を送ると、', '名前入りの花火が開く'), ('点呼', 'その場の全員の名前が', '順番に空へ')],
    btn=('ダウンロード', 'クイックスタート', '使い方', '問題を報告'), nav=('コマンド', '性能', '仕組み', '更新', 'よくある質問', '著作権'),
    arch=('ウェブエディター', 'ドラッグで編成', 'ショーのファイル', 'JSON · 相対座標', '場所', '位置と向き', '予約', 'カウントダウンと告知', '参加', '観客の花火', '打ち上げ', '上限 · 自動で軽く', 'クライアント', '花火を描画')),
}

CSS = ('.f{animation:f 1.6s linear infinite}@keyframes f{to{stroke-dashoffset:-24}}'
       '.p{animation:p 3.2s linear infinite}@keyframes p{from{stroke-dashoffset:0}to{stroke-dashoffset:-100}}'
       '.u{animation:u 5s ease-in-out infinite}@keyframes u{50%{transform:translateY(-7px)}}'
       '.d{animation:d 6s cubic-bezier(.3,.8,.4,1) infinite backwards}@keyframes d{0%{transform:translateY(-28px);opacity:0}9%,86%{transform:none;opacity:1}94%,100%{opacity:0}}'
       '.l{animation:l 6s linear infinite backwards}@keyframes l{0%,6%{opacity:0}12%,80%{opacity:1}88%,100%{opacity:0}}'
       '.r{animation:r 3s ease-out infinite backwards;transform-box:fill-box;transform-origin:center}@keyframes r{0%{transform:scale(.35);opacity:.9}100%{transform:scale(1);opacity:0}}'
       + CSS_MORE + '@media(prefers-reduced-motion:reduce){*{animation:none!important}}')

def text(x, y, s, size, fill, weight=400, anchor='start', extra=''):
    return f'<text x="{x}" y="{y}" font-size="{size}" fill="{fill}" font-weight="{weight}" text-anchor="{anchor}" {extra}>{escape(s)}</text>'

def icon(name, x, y, size, color, wide=1.7):
    return f'<path transform="translate({x} {y}) scale({size/24:.3f})" d="{ICON[name]}" fill="none" stroke="{color}" stroke-width="{wide}" stroke-linecap="round" stroke-linejoin="round"/>'

def svg(lang, w, h, body, label):
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}" role="img" lang="{lang}" xml:lang="{lang}" aria-label="{escape(label, True)}" '
            f'font-family="{FONT[lang]}"><style>{CSS}</style>{body}</svg>\n')

def cube(x, y, s, tone, h=None, cls='', style=''):
    """等距方块，(x, y) 是底面中心，s 是半宽，h 是高"""
    h, (t, l, r), k = h or s * 1.1, TONE[tone] if isinstance(tone, str) else tone, s / 2
    f = lambda pts, c: f'<path d="M{"L".join(f"{a:.1f} {b:.1f}" for a, b in pts)}Z" fill="{c}"{edge}/>'
    edge = ' stroke="#9fb5c5" stroke-width=".8" stroke-linejoin="round"' if tone == 'white' else ''
    return (f'<g class="{cls}" style="{style}">' + f([(x - s, y), (x, y + k), (x, y + k - h), (x - s, y - h)], l) + f([(x + s, y), (x, y + k), (x, y + k - h), (x + s, y - h)], r)
            + f([(x - s, y - h), (x, y - k - h), (x + s, y - h), (x, y + k - h)], t) + '</g>')

def plate(x, y, w, c, d=9):
    h = w / 2
    return (f'<path d="M{x-w} {y}L{x} {y+h}V{y+h+d}L{x-w} {y+d}Z" fill="{c["left"]}"/><path d="M{x+w} {y}L{x} {y+h}V{y+h+d}L{x+w} {y+d}Z" fill="{c["right"]}"/>'
            f'<path d="M{x-w} {y}L{x} {y-h}L{x+w} {y}L{x} {y+h}Z" fill="{c["top"]}" stroke="{c["line"]}"/>')

def flow(d, c, n=1, wide=2.2):
    return (f'<path class="f" d="{d}" fill="none" stroke="{c["wire"]}" stroke-width="{wide}" stroke-dasharray="7 5"/>'
            + ''.join(f'<path class="p" style="animation-delay:-{i*3.2/n:.1f}s" pathLength="100" d="{d}" fill="none" stroke="{c["dot"]}" stroke-width="{wide*1.9:.1f}" stroke-linecap="round" stroke-dasharray="3 97"/>' for i in range(n)))

def ripple(x, y, w, color=GOOD):
    return ''.join(f'<ellipse class="r" style="animation-delay:{i*1.5}s" cx="{x}" cy="{y}" rx="{w}" ry="{w/2}" fill="none" stroke="{color}" stroke-width="2"/>' for i in range(2))

YES = 'M-5 0l3.5 3.5L5 -4'
def badge(x, y, c, color=GOOD, d=YES):
    return f'<circle cx="{x}" cy="{y}" r="13" fill="{c["top"]}" stroke="{color}" stroke-width="2"/><path d="{d}" transform="translate({x} {y})" fill="none" stroke="{color}" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"/>'

def ghost(x, y, s, h, c):
    """虚线方框"""
    return f'<path d="M{x-s} {y}V{y-h}L{x} {y-h-s/2}L{x+s} {y-h}V{y}L{x} {y+s/2}ZM{x-s} {y-h}L{x} {y-h+s/2}L{x+s} {y-h}M{x} {y-h+s/2}V{y+s/2}" fill="none" stroke="{c["wire"]}" stroke-width="1.5" stroke-dasharray="4 3"/>'

HUE = {'gold': ('#ffe9a0', '#ffc53d', '#f08a24'), 'red': ('#ffd0a8', '#ff6a5e', '#e0344a'), 'cyan': ('#d5fbff', '#4fd6e2', '#2a8fd8'), 'violet': ('#ecd9ff', '#b07cff', '#7a4be0')}

def burst(x, y, r, hue, delay=0.0, n=14, q=5):
    """像素烟花：方块沿射线散开，外圈垂下一点"""
    o = []
    for ring in range(1, q + 1):
        k, col = ring / q, HUE[hue][0 if ring < q * .45 else 1 if ring < q * .85 else 2]
        s = max(2.2, r * .075 * (1.15 - k * .35))
        for i in range(n):
            a = 2 * math.pi * (i + (ring % 2) * .5 * (ring == q)) / n
            px, py = x + math.cos(a) * r * k, y + math.sin(a) * r * k + r * .13 * k * k
            o.append(f'M{px-s/2:.1f} {py-s/2:.1f}h{s:.1f}v{s:.1f}h-{s:.1f}z' + f'|{col}')
    by = {}
    for p in o:
        d, col = p.split('|'); by.setdefault(col, []).append(d)
    return f'<g class="b" style="transform-origin:{x}px {y}px;animation-delay:-{1.8+delay:.1f}s">' + ''.join(f'<path d="{"".join(v)}" fill="{c}"/>' for c, v in by.items()) + '</g>'

def trail(x0, y0, x1, y1, delay, color='#ffd98a', w=3):
    return f'<path class="t" style="animation-delay:-{1.8+delay:.1f}s" pathLength="100" stroke-dasharray="100" d="M{x0} {y0}L{x1} {y1}" stroke="{color}" stroke-width="{w}" stroke-opacity=".75" stroke-linecap="round"/>'

def person(x, y, tone):
    return cube(x, y, 7, 'white', 12) + cube(x, y - 12, 6, tone, 9)

def hero_art(c):
    X, Y = 890, 392
    stars = ''.join(f'<rect x="{(i*197+61)%1200}" y="{(i*89+23)%300}" width="{2+i%2}" height="{2+i%2}" fill="#fff" opacity="{.25+(i%4)*.13:.2f}"/>' for i in range(60))
    o = [f'<rect width="1200" height="480" fill="url(#g)"/>{stars}', plate(X, Y, 250, c, 18), f'<path d="M{X-196} {Y}L{X} {Y-98}L{X+196} {Y}L{X} {Y+98}Z" fill="none" stroke="{c["wire"]}" stroke-dasharray="7 6" class="f"/>']
    for i, (x, y, tx, ty, r, hue, d) in enumerate([(X - 148, Y - 6, 690, 150, 74, 'red', 1.1), (X + 148, Y - 6, 1096, 140, 84, 'violet', 2.4), (X - 76, Y - 42, 792, 76, 58, 'cyan', 3.5), (X + 76, Y - 42, 1010, 250, 52, 'red', 4.2), (X, Y - 78, 900, 168, 138, 'gold', 0)]):
        o += [trail(x, y - 22, tx, ty, d), burst(tx, ty, r, hue, d, 22 if r > 100 else 14, 7 if r > 100 else 5), cube(x, y, 17, hue, 24)]
    o += [person(X - 72 + i * 36, Y + 52 - abs(2 - i) * 9, t) for i, t in enumerate(['cyan', 'red', 'gold', 'violet', 'cyan'])]
    return ''.join(o)

def track(x, y, c, k=1.0):
    """平台上的时间线：三条轨道和播放头"""
    o = []
    for row, items in enumerate([[(0, 26, 'gold'), (46, 20, 'red')], [(14, 34, 'cyan')], [(4, 18, 'violet'), (40, 30, 'gold')]]):
        bx, by = x + row * 24 * k, y - row * 12 * k
        o.append(f'<path d="M{bx:.0f} {by:.0f}l{78*k:.0f} {39*k:.0f}" stroke="{c["line"]}" stroke-width="{13*k:.0f}" stroke-linecap="round"/>')
        o += [f'<path d="M{bx+a*k:.1f} {by+a*k/2:.1f}l{w*k:.1f} {w*k/2:.1f}" stroke="{TONE[t][1]}" stroke-width="{9*k:.0f}" stroke-linecap="round"/>' for a, w, t in items]
    return ''.join(o)

def draw(name, c):
    X, Y = 200, 98
    if name == 'editor':
        return track(128, 92, c, 1.15) + f'<g class="s"><path d="M{X-34} {Y+28}l66 -33" stroke="{c["acc"]}" stroke-width="3" stroke-linecap="round"/><path d="M{X+32} {Y-5}v-20" stroke="{c["acc"]}" stroke-width="3" stroke-linecap="round"/></g>' + burst(298, 38, 30, 'gold', .4, 12, 4)
    if name == 'text':
        rows = {'H': '10101 10101 11111 10101 10101', 'I': '111 010 010 010 111'}
        o = [cube(X, Y + 6, 20, 'gold', 20)]
        for gx, letter in ((140, ['1001', '1001', '1111', '1001', '1001']), (212, ['111', '010', '010', '010', '111'])):
            for j, r in enumerate(letter):
                for i, v in enumerate(r):
                    if v == '1': o.append(f'<rect class="l" style="animation-delay:{(i+(gx>200)*5)*.22-2.6:.2f}s" x="{gx+i*14}" y="{6+j*13}" width="10" height="10" rx="2" fill="{HUE["gold" if gx<200 else "red"][1]}"/>')
        return ''.join(o)
    if name == 'place':
        return ghost(X, Y + 12, 58, 52, c) + f'<g class="u">{cube(X, Y+2, 14, "cyan", 14)}</g>' + ''.join(cube(X + d * 30, Y + 16 - abs(d) * 0 + d * 0, 8, 'gold', 8) for d in (-1, 1)) + f'<path d="M{X+74} 30h16m-8 -8v16" stroke="{c["acc"]}" stroke-width="2.6" stroke-linecap="round"/>'
    if name == 'exact':
        return (cube(X - 52, Y + 8, 16, 'red', 20) + trail(X - 52, Y - 20, X - 52, 34, 0, '#ee5f57') + burst(X - 52, 36, 32, 'gold', 0, 12, 4)
                + f'<circle cx="{X+40}" cy="58" r="33" fill="{c["top"]}" stroke="{c["acc"]}" stroke-width="3"/><path d="M{X+40} 58V34M{X+40} 58V38" stroke="{c["ink"]}" stroke-width="3.4" stroke-linecap="round"/>' + ''.join(f'<circle cx="{X+40+math.sin(a*math.pi/6)*26:.1f}" cy="{58-math.cos(a*math.pi/6)*26:.1f}" r="1.7" fill="{c["soft"]}"/>' for a in range(12)))
    if name == 'crowd':
        return burst(140, 34, 27, 'cyan', .2, 12, 4) + burst(262, 30, 25, 'violet', 1.9, 12, 4) + burst(202, 24, 22, 'gold', 3.2, 12, 4) + ''.join(person(X - 60 + i * 30, Y + 8 + (i % 2) * 14, t) for i, t in enumerate(['cyan', 'red', 'gold', 'violet', 'cyan']))
    if name == 'light':
        o = [cube(X - 50 + i * 26, Y - 24 + i * 13, 10, 'gold' if i < 3 else c['off'], [46, 40, 32, 24, 18][i], '' if i < 3 else 'l', f'animation-delay:{i*.3-2.6:.1f}s') for i in range(5)]
        return ''.join(o) + badge(286, 40, c)

def small(kind, i, c):
    X, Y = 132, 76
    if kind == 'steps':
        if i == 0: return ghost(X, Y, 25, 32, c) + cube(X, Y, 25, 'gold', 32, 'd')
        if i == 1: return ghost(X, Y + 4, 46, 30, c) + cube(X, Y + 4, 11, 'cyan', 12, 'u')
        return cube(X, Y + 2, 15, 'red', 20) + trail(X, Y - 20, X, 30, 0) + burst(X, 32, 30, 'gold', 0, 12, 4)
    if kind == 'timing':
        if i == 0: return cube(X, Y + 2, 14, 'violet', 16) + burst(X, 34, 28, 'red', 0, 12, 4) + badge(194, 26, c, c['acc'], 'M0 -6V0h5')
        if i == 1: return ''.join(cube(X - 44 + k * 29, Y - 22 + k * 15, 12, c['off'], 16) + cube(X - 44 + k * 29, Y - 22 + k * 15, 12, 'gold', 16, 'l', f'animation-delay:{k*.7-3:.1f}s') for k in range(4))
        return cube(X - 24, Y + 2, 15, 'cyan', 26) + cube(X + 22, Y + 10, 12, 'wood', 14) + f'<g class="u">{icon("moon", 146, 8, 40, c["acc"], 2)}</g>'
    if i == 0: return person(X - 14, Y + 8, 'red') + burst(168, 34, 27, 'cyan', 0, 12, 4) + f'<path d="M126 60l18 -12" stroke="{c["acc"]}" stroke-width="2.4" stroke-dasharray="3 4" stroke-linecap="round"/>'
    if i == 1: return person(X + 16, Y + 6, 'gold') + icon('chat', 74, 18, 40, c['acc'], 1.8) + burst(182, 28, 22, 'violet', .8, 12, 4)
    return ''.join(person(X - 42 + k * 28, Y - 12 + k * 12, t) + f'<g class="l" style="animation-delay:{k*.7-3:.1f}s">{burst(X-42+k*28, 22+k*8, 13, t, 0, 8, 3).replace("class=\"b\"", "")}</g>' for k, t in enumerate(['cyan', 'red', 'gold', 'violet']))

def frame(lang, W, H, body, label, r):
    return svg(lang, W, H, f'<defs><clipPath id="r"><rect width="{W}" height="{H}" rx="{r}"/></clipPath>{DEFS}</defs><g clip-path="url(#r)"><rect width="{W}" height="{H}" fill="url(#b)"/>{body}</g>'
               f'<rect x=".5" y=".5" width="{W-1}" height="{H-1}" rx="{r-.5}" fill="none" stroke="{THEME["dark"]["line"]}"/>', label)

def hero(lang):
    t, c, k = T[lang], THEME['dark'], T[lang]['size']
    o = [hero_art(c), text(72, 118, t['name'], 42, '#fff', 750), text(72, 156, t['sub'], 19, c['soft']), text(72, 252, t['slogan'][0], k, '#fff', 750),
         text(72, 252 + round(k * 1.36), t['slogan'][1], k, c['acc'], 750), text(72, 424, t['foot'], 16, c['soft'])]
    return frame(lang, 1200, 480, ''.join(o), f'{t["name"]}: {t["slogan"][0]} {t["slogan"][1]}', 20)

def scene(lang, i, theme):
    c, (t, a, b) = THEME[theme], T[lang]['cards'][i]
    return svg(lang, 400, 262, plate(200, 98, 122, c) + draw(SCENES[i], c) + text(200, 200, t, 18, c['ink'], 700, 'middle') + text(200, 224, a, 14, c['soft'], anchor='middle') + text(200, 244, b, 14, c['soft'], anchor='middle'), f'{t}: {a} {b}')

def card(lang, kind, i, theme):
    c, (t, a, b) = THEME[theme], T[lang][kind][i]
    o = [flow('M132 76H268', c) if i < 2 else '', flow('M-4 76H132', c) if i else ''] if kind == 'steps' else []
    o += [plate(132, 76, 74, c, 7), small(kind, i, c)]
    name = f'<tspan fill="{c["acc"]}">{i+1}</tspan>  {escape(t)}' if kind == 'steps' else escape(t)
    return svg(lang, 264, 200, ''.join(o) + f'<text x="132" y="148" font-size="17" font-weight="700" text-anchor="middle" fill="{c["ink"]}">{name}</text>'
               + text(132, 171, a, 13.5, c['soft'], anchor='middle') + text(132, 190, b, 13.5, c['soft'], anchor='middle'), f'{t}: {a} {b}')

def button(lang, i, theme):
    s, main, c = T[lang]['btn'][i], i == 0, THEME[theme]
    x = 100 - (28 + sum(15.5 if ord(k) > 0x2e7f else 8.6 for k in s)) / 2
    return svg(lang, 200, 48, f'<rect x="1" y="1" width="198" height="46" rx="23" fill="{MAIN if main else "none"}" stroke="{MAIN if main else c["wire"]}" stroke-width="1.5"/>'
               + icon(BTN[i], round(x), 14, 20, ON_MAIN if main else c['acc']) + text(round(x) + 28, 29.5, s, 15.5, ON_MAIN if main else c['ink'], 650), s)

def nav(lang, i, theme):
    s, c = T[lang]['nav'][i], THEME[theme]
    return svg(lang, 130, 64, icon(NAV[i], 53, 6, 24, c['acc']) + text(65, 52, s, 13, c['ink'], 600, 'middle'), s)

def arch(lang):
    """一进、一分三、再汇合的流程图"""
    a, c = T[lang]['arch'], THEME['dark']
    L, D, F, O, mid, o = (98, 234), (296, 234), (732, 234), (900, 234), [(514, 84), (514, 234), (514, 384)], []
    o.append(flow(f'M{L[0]} 234H{D[0]}', c))
    for x, y in mid: o += [flow(f'M{D[0]} 234H396V{y}H{x}' if y != 234 else f'M{D[0]} 234H{x}', c), flow(f'M{x} {y}H636V234H{F[0]}' if y != 234 else f'M{x} 234H{F[0]}', c)]
    o.append(flow(f'M{F[0]} 234H{O[0]}', c))
    def node(p, name, sub, tone, s=24, h=30):
        x, y = p
        return plate(x, y, 50, c, 6) + cube(x, y, s, tone, h) + text(x, y + 57, name, 16, c['ink'], 700, 'middle') + (text(x, y + 76, sub, 13, c['soft'], anchor='middle') if sub else '')
    o += [node(L, a[0], a[1], 'white', 20, 20), node(D, a[2], a[3], ARCH[0])] + [node(mid[i], a[4 + i * 2], a[5 + i * 2], ARCH[1 + i], 22, 24) for i in range(3)] + [node(F, a[10], a[11], ARCH[4], 24, 38), node(O, a[12], a[13], ARCH[5], 22, 22)]
    return frame(lang, 1000, 484, ''.join(o), ' → '.join([a[0], a[2], ' / '.join(a[4:10:2]), a[10], a[12]]), 17)

if __name__ == '__main__':
    for lang in T:
        d = HERE / lang; d.mkdir(exist_ok=True)
        for f in d.glob('*.svg'): f.unlink()
        out = {'hero': hero(lang), 'arch': arch(lang)}
        for th in THEME:
            out |= {f'scene-{n}-{th}': scene(lang, i, th) for i, n in enumerate(SCENES)}
            out |= {f'{k}-{i+1}-{th}': card(lang, k, i, th) for k in GROUPS for i in range(3)}
            out |= {f'btn-{n}-{th}': button(lang, i, th) for i, n in enumerate(BTN)}
            out |= {f'nav-{n}-{th}': nav(lang, i, th) for i, n in enumerate(NAV)}
        for n, s in out.items(): (d / f'{n}.svg').write_text(s, encoding='utf-8', newline='\n')
        print(lang, len(out))
