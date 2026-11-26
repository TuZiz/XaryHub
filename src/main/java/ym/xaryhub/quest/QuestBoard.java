package ym.xaryhub.quest;

import ym.xaryhub.config.HubSettings;
import ym.xaryhub.render.XerrHudRenderer;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public final class QuestBoard {
    private CompletableFuture<Map<String,String>> pending;
    private ym.quest.hud.XerrHudRenderer nativeText;

    public void reset() { pending = null; }

    public void refresh(Player player, Plugin plugin, HubSettings config, XerrHudRenderer board) {
        if (!(plugin instanceof ym.quest.Quest quests) || !quests.isEnabled()) {
            reset();
            board.remove(player);
            return;
        }
        if (pending == null) pending = quests.sidebarData(player);
        if (!pending.isDone()) return;
        var result = pending;
        pending = null;
        var data = result.getNow(Map.of());
        if (data.isEmpty()) { board.remove(player); return; }
        if (nativeText == null) {
            nativeText = new ym.quest.hud.XerrHudRenderer(new ym.quest.hud.HudSettings(
                true,"quest_tracker","quest_complete",20,72,112,6,4,26,config.questTemplates,config.questColors));
        }
        var fields = new java.util.HashMap<String,String>();
        data.forEach((key,value) -> fields.put(key,nativeText.styled(key,value)));
        board.submit(player,fields);
    }
}
