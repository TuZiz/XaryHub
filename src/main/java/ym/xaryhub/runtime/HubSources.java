package ym.xaryhub.runtime;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import ym.xaryhub.config.HubDefinition;
import ym.xaryhub.render.HudLayout;

/** Routes optional integrations only after checking enabled dependencies. Global scheduler only. */
public final class HubSources {
    private HubSources() {}
    public static Supplier<HubSource> prepare(JavaPlugin plugin,HubDefinition hub) {
        return switch (hub.type()) {
            case "farm" -> {
                Plugin farm=required(plugin,"NextDoorFarm");
                yield ym.xaryhub.farm.FarmHubSource.prepare(hub,(ym.nextdoorfarm.NextDoorFarm)farm);
            }
            case "quest" -> ym.xaryhub.quest.QuestHubSource.prepare(hub,required(plugin,"Quest"));
            default -> {
                var layout=HudLayout.template(hub.yaml(),hub.id());
                layout.layout().addAssetsPosition();
                var templates=new LinkedHashMap<String,String>();
                var elements=hub.yaml().getConfigurationSection("elements");
                for (String key:elements.getKeys(false)) {
                    if (hub.yaml().getBoolean("elements."+key+".enabled",true) && elements.isString(key+".text"))
                        templates.put(key,elements.getString(key+".text"));
                }
                var data=Map.copyOf(templates);
                Plugin papi=plugin.getServer().getPluginManager().getPlugin("PlaceholderAPI");
                if (papi!=null && !papi.isEnabled()) papi=null;
                final Plugin available=papi;
                yield () -> new TemplateHubSource(layout,data,available);
            }
        };
    }
    private static Plugin required(JavaPlugin plugin,String name) {
        Plugin found=plugin.getServer().getPluginManager().getPlugin(name);
        if (found==null || !found.isEnabled()) throw new IllegalArgumentException("optional data source "+name+" unavailable");
        return found;
    }
}
