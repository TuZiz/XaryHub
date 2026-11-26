package ym.xaryhub.farm;

import java.util.function.Supplier;
import org.bukkit.entity.Player;
import ym.nextdoorfarm.NextDoorFarm;
import ym.nextdoorfarm.farm.FieldGuide;
import ym.xaryhub.config.HubDefinition;
import ym.xaryhub.config.HubFiles;
import ym.xaryhub.config.HubSettings;
import ym.xaryhub.render.XerrHudRenderer;
import ym.xaryhub.runtime.HubSource;

/** Optional NextDoorFarm adapter, instantiated only after dependency and explicit hub enable checks. */
public final class FarmHubSource implements HubSource {
    private final NextDoorFarm farm;
    private final HubSettings settings;
    private final XerrHudRenderer renderer;
    private final ToolBelt tools;
    private final FarmGoalHud goals;
    public static Supplier<HubSource> prepare(HubDefinition hub,NextDoorFarm farm) {
        var settings=new HubSettings(hub.yaml(),null,hub.interval(),hub.id());
        settings.fieldHud.layout().addAssetsPosition();
        var goals = HubFiles.bool(hub.yaml(),"tutorial.enabled",false) && supportsTutorial(farm)
            ? FarmGoalHud.prepare(hub.yaml(),hub.id()) : null;
        return () -> new FarmHubSource(hub,settings,farm,goals);
    }
    private static boolean supportsTutorial(NextDoorFarm farm) {
        try {
            FieldGuide.View.class.getMethod("goal").getReturnType().getMethod("lines");
            return true;
        } catch (NoSuchMethodException failure) {
            farm.getLogger().warning("XaryHub farm tutorial requires NextDoorFarm 0.4.40 or later.");
            return false;
        }
    }

    private FarmHubSource(HubDefinition hub,HubSettings settings,NextDoorFarm farm,FarmGoalHud.Prepared goals) {
        this.farm=farm;this.settings=settings;renderer=XerrHudRenderer.sidebar(settings.fieldHud);
        tools=hub.yaml().getBoolean("tools.enabled",false)?new ToolBelt(hub.yaml(),hub.id()):null;
        this.goals = goals == null ? null : new FarmGoalHud(goals);
    }
    @Override public boolean refresh(Player player,Runnable beforeShow) {
        if (!farm.isEnabled()) return false;
        var guide=farm.fieldGuide();
        var view=guide==null?null:guide.at(player,System.currentTimeMillis());
        if (view==null) return false;
        beforeShow.run();
        if (tools!=null) tools.draw(player,view.tools(),settings.overview,System.currentTimeMillis());
        if (goals!=null) goals.draw(player,view.goal(),view.own());
        if (view.tools()!=null) renderer.components(player,settings.overview.fields(view,farm));
        else {
            var fields=settings.farmText.fields(view);
            renderer.show(player,HubSettings.render(settings.farmTitle,fields),
                settings.area.stream().map(row -> HubSettings.render(row,fields)).toList());
        }
        return true;
    }
    @Override public void hide(Player player) {
        if (tools!=null) tools.hide(player);
        if (goals!=null) goals.hide(player);
        renderer.remove(player);
    }
}
