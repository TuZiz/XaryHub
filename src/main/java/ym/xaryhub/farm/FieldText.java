package ym.xaryhub.farm;

import ym.xaryhub.config.HubSettings;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.file.YamlConfiguration;
import ym.nextdoorfarm.farm.FieldGuide.View;

public final class FieldText {
    private final Map<String,String> templates = new HashMap<>();
    public FieldText(YamlConfiguration language) {
        for (String key : "host beds heading harvest pick water visit expand sow grow claim path loading".split(" ")) {
            if (!language.isString("text." + key)) throw new IllegalArgumentException("hubs/farm.yml text." + key + "=" + language.get("text." + key));
            templates.put(key, language.getString("text." + key));
        }
        if (language.isString("text.title")) templates.put("title", language.getString("text.title"));
    }
    public Map<String,Component> fields( View view) {
        var values = new HashMap<String,Component>();
        values.put("host", Component.text(view.host()));
        values.put("beds", Component.text(view.beds()));
        values.put("planted", Component.text(view.planted()));
        values.put("ready", Component.text(view.ready()));
        values.put("time", Component.text("%d:%02d".formatted(view.seconds()/60, view.seconds()%60)));
        if (templates.containsKey("title")) values.put("title", HubSettings.render(templates.get("title"),values));
        values.put("heading", HubSettings.render(templates.get("heading"),values));
        values.put("host-line", HubSettings.render(templates.get("host"),values));
        values.put("beds-line", HubSettings.render(templates.get("beds"),values));
        values.put("action", HubSettings.render(Objects.requireNonNull(templates.get(view.action())),values));
        return values;
    }
}
