package ym.xaryhub.quest;

import java.util.function.Supplier;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import ym.xaryhub.config.HubDefinition;
import ym.xaryhub.config.HubSettings;
import ym.xaryhub.render.XerrHudRenderer;
import ym.xaryhub.runtime.HubSource;

/** Optional Quest adapter. No Quest classes are referenced by the default empty bootstrap. */
public final class QuestHubSource implements HubSource {
    private final Plugin quest;
    private final HubSettings settings;
    private final QuestBoard board=new QuestBoard();
    private final XerrHudRenderer renderer;
    public static Supplier<HubSource> prepare(HubDefinition hub,Plugin quest) {
        var settings=new HubSettings(null,hub.yaml(),hub.interval(),hub.id());
        settings.journalHud.layout().addAssetsPosition();
        return () -> new QuestHubSource(settings,quest);
    }
    private QuestHubSource(HubSettings settings,Plugin quest) {
        this.settings=settings;this.quest=quest;renderer=XerrHudRenderer.sidebar(settings.journalHud);
    }
    @Override public boolean refresh(Player player,Runnable beforeShow) {
        if (!quest.isEnabled()) return false;
        beforeShow.run();
        board.refresh(player,quest,settings,renderer);
        return true;
    }
    @Override public void hide(Player player) { board.reset();renderer.remove(player); }
}
