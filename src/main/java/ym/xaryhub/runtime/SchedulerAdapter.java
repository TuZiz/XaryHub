package ym.xaryhub.runtime;

import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** Paper/Folia ownership boundary. Business code holds only cancellable task handles. */
public final class SchedulerAdapter {
    private final JavaPlugin plugin;
    public SchedulerAdapter(JavaPlugin plugin) { this.plugin=plugin; }
    public void global(Runnable action) {
        if (plugin.isEnabled()) plugin.getServer().getGlobalRegionScheduler().execute(plugin,() -> {
            if (plugin.isEnabled()) action.run();
        });
    }
    public Runnable repeat(Player player,Runnable action,Runnable retired,int interval) {
        var task=player.getScheduler().runAtFixedRate(plugin,t -> action.run(),retired,1,interval);
        return task==null ? () -> {} : task::cancel;
    }
    public Runnable nextTick(Player player,Runnable action) {
        var task=player.getScheduler().run(plugin,t -> action.run(),null);
        return task==null ? () -> {} : task::cancel;
    }
}
