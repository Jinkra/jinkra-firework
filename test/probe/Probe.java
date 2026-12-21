import org.bukkit.Bukkit; import org.bukkit.command.*; import org.bukkit.event.*; import org.bukkit.event.entity.*; import org.bukkit.plugin.java.JavaPlugin; import org.bukkit.plugin.RegisteredListener;
public class Probe extends JavaPlugin implements Listener {
  int n; long worst; 
  public void onEnable(){ Bukkit.getPluginManager().registerEvents(this,this);}
  @EventHandler public void x(FireworkExplodeEvent e){ var l=e.getEntity().getLocation(); getLogger().info("BOOM "+System.currentTimeMillis()+" "+String.format("%.2f %.2f %.2f",l.getX(),l.getY(),l.getZ())+" fx="+e.getEntity().getFireworkMeta().getEffectsSize()); n++; }
  @EventHandler public void t(com.destroystokyo.paper.event.server.ServerTickEndEvent e){ worst=Math.max(worst,(long)(e.getTickDuration()*1000)); }
  public boolean onCommand(CommandSender s, Command c, String l, String[] a){
    var p=Bukkit.getPluginManager().getPlugin("JinkraFireworks");
    long tasks=Bukkit.getScheduler().getPendingTasks().stream().filter(t->t.getOwner()==p).count();
    long th=Thread.getAllStackTraces().keySet().stream().filter(t->t.getName().contains("JinkraFireworks")||t.getName().contains("HTTP-Dispatcher")).count();
    long tk=0; for(var w:Bukkit.getWorlds()) tk+=w.getPluginChunkTickets().getOrDefault(p,java.util.List.of()).size();
    long fw=0; for(var w:Bukkit.getWorlds()) fw+=w.getEntitiesByClass(org.bukkit.entity.Firework.class).size();
    getLogger().info("STAT tasks="+tasks+" listeners="+HandlerList.getRegisteredListeners(p).size()+" threads="+th+" tickets="+tk+" fireworks="+fw+" booms="+n+" worstTickUs="+worst); n=0; worst=0; return true; }
}
