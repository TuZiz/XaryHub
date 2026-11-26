package ym.xaryhub.config;

import ym.xaryhub.farm.FieldText;
import ym.xaryhub.render.HudLayout;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class HubSettings {
    public final int interval;
    public final FieldText farmText;
    public final ym.xaryhub.farm.FarmOverview overview;
    public final List<String> garden, area;
    public final String farmTitle;
    public final Map<String,String> questTemplates, questColors;
    public final boolean quests;
    public final HudLayout fieldHud, journalHud;

    public HubSettings(YamlConfiguration farm,YamlConfiguration quest,int refresh,String id) {
        interval=refresh;
        String farmFile = "hubs/farm.yml";
        overview = farm==null?null:new ym.xaryhub.farm.FarmOverview(farm);
        fieldHud = farm==null?null:HudLayout.create(farm,true,id);
        farmText = farm==null?null:new FieldText(farm);
        farmTitle = farm==null?"":string(farm,farmFile,"title");
        garden = farm==null?List.of():rows(farm,farmFile,"garden-lines");
        area = farm==null?List.of():rows(farm,farmFile,"area-lines");
        String questFile = "hubs/quest.yml";
        if (quest==null) { journalHud=null;quests=false;questColors=Map.of();questTemplates=Map.of();return; }
        journalHud = HudLayout.create(quest,false,id);
        checkJournal(quest);
        quests = quest.getBoolean("enabled");
        var colors = quest.getConfigurationSection("color-map");
        questColors = colors == null ? Map.of() : colors.getValues(false).entrySet().stream()
            .collect(java.util.stream.Collectors.toUnmodifiableMap(e -> e.getKey().toUpperCase(java.util.Locale.ROOT), e -> {
                if (!(e.getValue() instanceof String value) || !value.matches("#[0-9a-fA-F]{6}")
                    || !e.getKey().matches("#[0-9a-fA-F]{6}")) throw new IllegalArgumentException("hubs/quest.yml color-map."+e.getKey());
                return value.toUpperCase(java.util.Locale.ROOT);
            }));
        questTemplates = quest.getConfigurationSection("text").getValues(false).entrySet().stream()
            .collect(java.util.stream.Collectors.toUnmodifiableMap(Map.Entry::getKey,e -> (String)e.getValue()));
    }
    public static void checkJournal(YamlConfiguration quest) {
        if (!quest.isBoolean("enabled") || !quest.isConfigurationSection("text"))
            throw new IllegalArgumentException("hubs/quest.yml enabled/text");
        quest.getConfigurationSection("text").getValues(false).forEach((key,value) -> {
            if (!(value instanceof String template) || !template.contains("{value}"))
                throw new IllegalArgumentException("hubs/quest.yml text."+key+"="+value);
        });
    }
    public static String string(YamlConfiguration y, String path, String key) {
        if (!y.isString(key)) throw new IllegalArgumentException(path + " expected text at " + key + ": " + y.get(key));
        return y.getString(key);
    }
    public static List<String> rows(YamlConfiguration y, String path, String key) {
        var lines = y.getList(key);
        if (lines == null || lines.isEmpty() || lines.size() > 15 || lines.stream().anyMatch(v -> !(v instanceof String)))
            throw new IllegalArgumentException(path + " " + key + "=" + lines + " expected 1..15 text lines");
        return y.getStringList(key);
    }
    public static Component render(String template, Map<String,Component> values) {
        return MiniMessage.miniMessage().deserialize(template, TagResolver.resolver(values.entrySet().stream()
            .map(entry -> Placeholder.component(entry.getKey(), entry.getValue())).toList()));
    }
}
