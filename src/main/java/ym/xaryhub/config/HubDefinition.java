package ym.xaryhub.config;

import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;

/** Parsed off-thread; YAML is published once and consumed read-only. Entity checks require its owner. */
public record HubDefinition(String id,String type,int interval,int priority,String permission,
        List<String> worlds,List<String> excludedWorlds,boolean resourcePack,boolean hideDead,
        boolean hideInventory,YamlConfiguration yaml) {
    public static HubDefinition parse(String id,YamlConfiguration yaml,int defaultInterval) {
        String type=yaml.getString("type","layout");
        if (!List.of("layout","farm","quest").contains(type))
            throw new IllegalArgumentException("type="+type+" expected layout, farm or quest");
        if (yaml.contains("permission") && !yaml.isString("permission"))
            throw new IllegalArgumentException("permission must be text");
        return new HubDefinition(id,type,HubFiles.integer(yaml,"refresh-ticks",defaultInterval,1,1200),
            HubFiles.integer(yaml,"priority",0,-10000,10000),yaml.getString("permission",""),
            strings(yaml,"worlds"),strings(yaml,"excluded-worlds"),
            HubFiles.bool(yaml,"require-resource-pack",true),HubFiles.bool(yaml,"hide-when-dead",true),
            HubFiles.bool(yaml,"hide-in-inventory",true),yaml);
    }
    private static List<String> strings(YamlConfiguration yaml,String key) {
        if (!yaml.contains(key)) return List.of();
        var raw=yaml.getList(key);
        if (raw==null || raw.stream().anyMatch(x -> !(x instanceof String)))
            throw new IllegalArgumentException(key+" expected a block list of world names");
        return List.copyOf(yaml.getStringList(key));
    }
    public boolean matches(Player player) {
        return matches(player,hideInventory && isContainer(player.getOpenInventory().getType()));
    }
    public boolean matches(Player player,boolean containerOpen) {
        if (!player.hasPermission("xaryhub.use") || (!permission.isBlank() && !player.hasPermission(permission))) return false;
        if ((resourcePack && !player.hasResourcePack()) || (hideDead && player.isDead())) return false;
        String world=player.getWorld().getName();
        if ((!worlds.isEmpty() && !worlds.contains(world)) || excludedWorlds.contains(world)) return false;
        return !hideInventory || !containerOpen;
    }
    public static boolean isContainer(InventoryType type) {
        return type!=InventoryType.CRAFTING && type!=InventoryType.CREATIVE;
    }
}
