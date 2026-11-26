package ym.xaryhub;

import org.bukkit.plugin.java.JavaPlugin;
import ym.xaryhub.runtime.HubRuntime;
import ym.xaryhub.runtime.SchedulerAdapter;
import ym.xaryhub.config.HubCatalog;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;

/** Lifecycle only. No resources or configuration are installed automatically. */
public final class XaryHub extends JavaPlugin {
    private HubRuntime runtime;
    private ExecutorService loader;
    @Override public void onEnable() {
        var scheduler=new SchedulerAdapter(this);
        loader=Executors.newSingleThreadExecutor(Thread.ofPlatform().name("XaryHub-config").factory());
        loader.execute(() -> {
            try {
                var catalog=HubCatalog.read(getDataFolder().toPath(),message -> getLogger().warning(message));
                if (!isEnabled() || Thread.currentThread().isInterrupted()) return;
                scheduler.global(() -> {
                    runtime=new HubRuntime(this,scheduler,catalog);
                    getLogger().info("XaryHub "+getPluginMeta().getVersion()+" | "+getServer().getName()
                        +" "+getServer().getMinecraftVersion()+" | Java "+Runtime.version().feature()
                        +" | schema 1/2 | configured hubs="+catalog.hubs().size()+" | active hubs="+runtime.size());
                });
            } catch (Exception error) {
                getLogger().log(Level.SEVERE,"XaryHub configuration load failed: "+getDataFolder()+"; no hubs started",error);
            }
        });
    }
    @Override public void onDisable() {
        if (loader!=null) loader.shutdownNow();
        if (runtime!=null) runtime.close();
        runtime=null;
    }
}