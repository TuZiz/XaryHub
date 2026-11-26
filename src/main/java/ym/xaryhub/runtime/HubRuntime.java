package ym.xaryhub.runtime;

import com.hiusers.xerr.api.container.BossbarHudRenderer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.logging.Level;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.*;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.plugin.java.JavaPlugin;
import ym.xaryhub.config.HubCatalog;
import ym.xaryhub.config.HubDefinition;

/** Explicitly configured per-player hub sessions. No hubs means no listeners and no refresh tasks. */
public final class HubRuntime implements Listener,AutoCloseable {
    private static final String QUEST_SIDEBAR_OWNER="xaryhub-farm-sidebar";
    private static final String NATIVE_QUEST_TRACKER="quest:tracker";
    private record Prepared(HubDefinition definition,Supplier<HubSource> factory) {}
    private record Entry(HubDefinition definition,HubSource source) {}
    private final JavaPlugin plugin;
    private final SchedulerAdapter scheduler;
    private final List<Prepared> hubs=new ArrayList<>();
    private final Map<UUID,Session> sessions=new ConcurrentHashMap<>();
    private volatile boolean closed;
    public HubRuntime(JavaPlugin plugin,SchedulerAdapter scheduler,HubCatalog catalog) {
        this.plugin=plugin;this.scheduler=scheduler;
        for (var hub:catalog.hubs()) {
            try { hubs.add(new Prepared(hub,HubSources.prepare(plugin,hub))); }
            catch (RuntimeException|LinkageError error) {
                plugin.getLogger().log(Level.WARNING,"Hub disabled: hubs/"+hub.id()+".yml type="+hub.type(),error);
            }
        }
        if (hubs.isEmpty()) return;
        plugin.getServer().getPluginManager().registerEvents(this,plugin);
        plugin.getServer().getOnlinePlayers().forEach(this::start);
    }
    public int size() { return hubs.size(); }
    private final class Session {
        final Player player;
        final List<Entry> entries=new ArrayList<>();
        final Map<String,Long> retryAt=new java.util.HashMap<>();
        final Map<String,Long> nextRefresh=new java.util.HashMap<>();
        final int poll;
        final boolean hidesInInventory;
        Runnable cancel=() -> {};
        Runnable cancelInventoryRefresh;
        Entry active;
        long tick;
        boolean stopped;
        boolean ownsQuestSidebar;
        Session(Player player) {
            this.player=player;
            for (var hub:hubs) entries.add(new Entry(hub.definition(),hub.factory().get()));
            poll=entries.stream().mapToInt(e -> e.definition().interval()).reduce(20,HubRuntime::gcd);
            hidesInInventory=entries.stream().anyMatch(e -> e.definition().hideInventory());
        }
        synchronized void poll() {
            tick+=poll;
            if (cancelInventoryRefresh==null) refresh(false);
        }
        private void refresh(boolean force) {
            if (stopped || closed || !plugin.isEnabled()) return;
            boolean containerOpen=hidesInInventory && HubDefinition.isContainer(player.getOpenInventory().getType());
            for (var entry:entries) {
                if (retryAt.getOrDefault(entry.definition().id(),0L)>tick || !entry.definition().matches(player,containerOpen)) continue;
                if (!force && nextRefresh.getOrDefault(entry.definition().id(),0L)>tick) {
                    if (active==entry) return;
                    continue;
                }
                try {
                    nextRefresh.put(entry.definition().id(),tick+entry.definition().interval());
                    if (entry.source().refresh(player,() -> activate(entry,containerOpen))) {
                        retryAt.remove(entry.definition().id());
                        return;
                    }
                    if (active==entry) hideActive();
                } catch (RuntimeException|LinkageError error) {
                    plugin.getLogger().log(Level.WARNING,"Hub refresh failed: hub="+entry.definition().id()+" player="+player.getUniqueId(),error);
                    if (active==entry) hideActive();
                    retryAt.put(entry.definition().id(),tick+1200);
                }
            }
            hideActive();
            if (!containerOpen) updateQuestSidebar(false);
        }
        private void activate(Entry entry,boolean containerOpen) {
            if (active!=entry) hideActive();
            boolean usesQuestSidebar=!entry.definition().type().equals("layout");
            if (usesQuestSidebar || !containerOpen) updateQuestSidebar(usesQuestSidebar);
            active=entry;
        }
        private void hideActive() {
            if (active==null) return;
            active.source().hide(player);
            active=null;
        }
        synchronized void inventoryOpened(InventoryType type) {
            if (active!=null && active.definition().hideInventory() && HubDefinition.isContainer(type)) hideActive();
        }
        synchronized void inventoryClosed(InventoryType type) {
            if (stopped || closed || !hidesInInventory || cancelInventoryRefresh!=null || !HubDefinition.isContainer(type)) return;
            cancelInventoryRefresh=scheduler.nextTick(player,this::resumeAfterInventory);
        }
        private synchronized void resumeAfterInventory() {
            cancelInventoryRefresh=null;
            if (stopped || closed || !plugin.isEnabled() || HubDefinition.isContainer(player.getOpenInventory().getType())) return;
            refresh(true);
        }
        synchronized void changeWorld() {
            hide();
            refresh(true);
        }
        synchronized void hide() {
            if (cancelInventoryRefresh!=null) {
                cancelInventoryRefresh.run();
                cancelInventoryRefresh=null;
            }
            hideActive();
            updateQuestSidebar(false);
            retryAt.clear();nextRefresh.clear();
        }
        private void updateQuestSidebar(boolean ownsSidebar) {
            if (ownsQuestSidebar==ownsSidebar) return;
            if (ownsSidebar) {
                player.setMetadata(QUEST_SIDEBAR_OWNER,new FixedMetadataValue(plugin,true));
                // Quest observes the marker on its own timer. Clear its last tracker before publishing ours.
                var renderer=BossbarHudRenderer.INSTANCE;
                if (renderer.getBossbarContext(player).getComponents().containsKey(NATIVE_QUEST_TRACKER)) {
                    renderer.removeLayout(player,NATIVE_QUEST_TRACKER);
                }
            } else player.removeMetadata(QUEST_SIDEBAR_OWNER,plugin);
            ownsQuestSidebar=ownsSidebar;
        }
        synchronized void stop() {
            stopped=true;cancel.run();hide();
        }
    }
    private static int gcd(int a,int b) { while (b!=0) { int r=a%b;a=b;b=r; }return a; }
    private void start(Player player) {
        if (closed) return;
        try {
            Session session=new Session(player);
            Session old=sessions.put(player.getUniqueId(),session);
            if (old!=null) old.stop();
            session.cancel=scheduler.repeat(player,session::poll,() -> sessions.remove(player.getUniqueId(),session),session.poll);
        } catch (RuntimeException|LinkageError error) {
            plugin.getLogger().log(Level.WARNING,"Hub session failed: player="+player.getUniqueId(),error);
        }
    }
    @EventHandler public void join(PlayerJoinEvent event) { start(event.getPlayer()); }
    @EventHandler public void world(PlayerChangedWorldEvent event) {
        var session=sessions.get(event.getPlayer().getUniqueId());
        if (session!=null) session.changeWorld();
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void inventoryOpen(InventoryOpenEvent event) {
        var session=sessions.get(event.getPlayer().getUniqueId());
        if (session!=null) session.inventoryOpened(event.getView().getType());
    }
    @EventHandler(priority=EventPriority.MONITOR)
    public void inventoryClose(InventoryCloseEvent event) {
        var session=sessions.get(event.getPlayer().getUniqueId());
        if (session!=null) session.inventoryClosed(event.getView().getType());
    }
    @EventHandler public void pack(PlayerResourcePackStatusEvent event) {
        var session=sessions.get(event.getPlayer().getUniqueId());
        if (session!=null) session.hide();
    }
    @EventHandler public void quit(PlayerQuitEvent event) {
        var session=sessions.remove(event.getPlayer().getUniqueId());
        if (session!=null) session.stop();
    }
    @Override public void close() {
        closed=true;HandlerList.unregisterAll((Listener)this);
        sessions.values().forEach(Session::stop);sessions.clear();
    }
}
