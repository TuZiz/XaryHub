package ym.xaryhub.farm;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

/** Player-owned persistent setting. Call only on the player's entity thread. */
public final class FarmGuidePreference {
    private static final NamespacedKey HIDDEN = new NamespacedKey("xaryhub", "farm_guide_hidden");

    private FarmGuidePreference() {}

    public static boolean enabled(Player player) {
        return !player.getPersistentDataContainer().has(HIDDEN, PersistentDataType.BYTE);
    }

    public static void toggle(Player player) {
        if (!player.hasPermission("nextdoorfarm.use") || !player.hasPermission("xaryhub.use")) return;
        var data = player.getPersistentDataContainer();
        if (enabled(player)) data.set(HIDDEN, PersistentDataType.BYTE, (byte) 1);
        else data.remove(HIDDEN);
    }
}
