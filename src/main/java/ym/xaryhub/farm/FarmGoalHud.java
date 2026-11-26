package ym.xaryhub.farm;

import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import ym.nextdoorfarm.farm.FarmTutorial.Goal;
import ym.xaryhub.config.HubSettings;
import ym.xaryhub.render.HudLayout;
import ym.xaryhub.render.XerrHudRenderer;

final class FarmGoalHud {
    private final XerrHudRenderer renderer;
    private final Map<String, Component> completed;

    record Prepared(HudLayout layout, Map<String, Component> completed) {}

    static Prepared prepare(YamlConfiguration yaml, String id) {
        var layout = HudLayout.farmGuide(yaml, id);
        layout.layout().addAssetsPosition();
        var completed = Map.of(
            "goal-title", completedLine(yaml, "title"),
            "goal-action", completedLine(yaml, "action"),
            "goal-benefit", completedLine(yaml, "benefit"));
        return new Prepared(layout, completed);
    }

    private static Component completedLine(YamlConfiguration yaml, String key) {
        return HubSettings.render(yaml.getString("tutorial.completed." + key, ""), Map.of());
    }

    FarmGoalHud(Prepared config) {
        renderer = new XerrHudRenderer(config.layout());
        completed = config.completed();
    }

    void draw(Player player, Goal goal, boolean ownGarden) {
        if ((goal == null && (!ownGarden || completed.get("goal-title").equals(Component.empty())))
                || !player.hasPermission("nextdoorfarm.use")
                || !FarmGuidePreference.enabled(player)) {
            hide(player);
            return;
        }
        renderer.components(player, goal == null ? completed : goal.lines());
    }

    void hide(Player player) { renderer.remove(player); }
}
