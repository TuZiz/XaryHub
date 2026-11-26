package ym.xaryhub.farm;

import java.util.HashMap;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.file.YamlConfiguration;
import ym.nextdoorfarm.NextDoorFarm;
import ym.nextdoorfarm.farm.FieldGuide.View;
import ym.xaryhub.config.HubSettings;

/** The seven fixed rows correspond to the two sections on the existing panel. */
public final class FarmOverview {
    private final YamlConfiguration yaml;
    public FarmOverview(YamlConfiguration yaml) { this.yaml = yaml; }

    private Component text(String key, Map<String,Component> tags) {
        var template = HubSettings.string(yaml,"hubs/farm.yml","overview."+key);
        if (key.equals("maturity")) template = template.replace("<crop> ", "").replace("<crop>", "").stripLeading();
        return HubSettings.render(template,tags);
    }
    public Component refill(String time) { return text("refill",Map.of("time",Component.text(time))); }

    public Map<String,Component> fields(View view, NextDoorFarm farm) {
        var fields = new HashMap<String,Component>();
        for (int i=0; i<7; i++) row(fields,i,Component.empty(),Component.empty());
        if (view.own()) {
            fields.put("title",text("home",Map.of()));
            row(fields,0,text("planted",Map.of()),pair("beds",view.planted(),view.beds()));
            row(fields,1,count("ripe",view.ready()),count("growing",view.planted()-view.ready()));
            if (view.seconds()>0)
                row(fields,2,farm.cropName(view.nextCrop()),text("maturity",Map.of(
                    "crop",Component.empty(),
                    "time",Component.text(maturityTime(view.seconds())))));
            row(fields,3,text("harvest",Map.of()),Component.empty());
            var order = yaml.isConfigurationSection("overview.order") ? view.order() : null;
            int lastHarvestRow = order == null ? 6 : 5;
            int i=4;
            for (var entry:view.harvest().entrySet()) {
                if (i == lastHarvestRow && view.harvest().size() > lastHarvestRow - 3) {
                    row(fields,i,count("more",view.harvest().size() - (i - 4)),Component.empty());
                    break;
                }
                row(fields,i++,farm.cropName(entry.getKey()),count("plants",entry.getValue()));
            }
            if (view.harvest().isEmpty()) row(fields,4,text("none",Map.of()),Component.empty());
            if (order != null) {
                String key = "order." + order.stage().name().toLowerCase(java.util.Locale.ROOT);
                row(fields,6,text(key,Map.of("crop",farm.cropName(order.offer().crop()))),
                    text("order.progress",Map.of("have",Component.text(order.harvested()),
                        "need",Component.text(order.offer().amount()))));
            }
        } else {
            fields.put("title",text("visitor",Map.of("host",Component.text(view.host()))));
            row(fields,0,text("available",Map.of()),count("portions",view.available()));
            row(fields,1,text("pickable",Map.of()),count("plants",view.ready()));
            row(fields,3,text("quota",Map.of()),Component.empty());
            row(fields,4,text("garden",Map.of()),pair("used",view.gardenUsed(),view.gardenMax()));
            row(fields,5,text("today",Map.of()),pair("used",view.dailyUsed(),view.dailyMax()));
            row(fields,6,text("reset",Map.of()),text("midnight",Map.of()));
        }
        return fields;
    }

    private static String maturityTime(long seconds) {
        if (seconds >= 86400) return "%d天%d时".formatted(seconds / 86400, seconds / 3600 % 24);
        if (seconds >= 3600) return "%d时%02d分".formatted(seconds / 3600, seconds / 60 % 60);
        return "%d分%02d秒".formatted(seconds / 60, seconds % 60);
    }

    private Component count(String key,int n) { return text(key,Map.of("n",Component.text(n))); }
    private Component pair(String key,int used,int max) {
        return text(key,Map.of("used",Component.text(used),"max",Component.text(max)));
    }
    private static void row(Map<String,Component> fields,int i,Component label,Component value) {
        fields.put("line"+i,label);
        fields.put("value"+i,value);
    }
}
