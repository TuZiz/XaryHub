package ym.xaryhub.farm;

import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import ym.nextdoorfarm.farm.FarmSupplies;
import ym.xaryhub.render.HudLayout;
import ym.xaryhub.render.XerrHudRenderer;

/** Player-owned session. Briefly highlight a supply when its stored quantity decreases. */
public final class ToolBelt {
    private final XerrHudRenderer renderer;
    public ToolBelt(org.bukkit.configuration.file.YamlConfiguration config,String id) {
        var layout=HudLayout.tools(config,id);
        layout.layout().addAssetsPosition();
        renderer=new XerrHudRenderer(layout);
    }
    private FarmSupplies previous;
    private final long[] highlights = new long[3];

    public void draw(Player player, FarmSupplies stock, FarmOverview text, long now) {
        var type = player.getOpenInventory().getType();
        if (stock == null || player.isDead() || !player.hasPermission("nextdoorfarm.use")
            || (type != InventoryType.CREATIVE && type != InventoryType.CRAFTING)) {
            hide(player);
            return;
        }
        if (previous != null) {
            if (stock.water()<previous.water()) highlights[0]=now+900;
            if (stock.fast()<previous.fast()) highlights[1]=now+900;
            if (stock.rich()<previous.rich()) highlights[2]=now+900;
        }
        previous=stock;
        long seconds=Math.max(0,(stock.nextWaterAt()-now+999)/1000);
        renderer.components(player,Map.of(
            "water",number(stock.water()+"/"+FarmSupplies.CAPACITY,stock.water(),0,0xd8eef5,now),
            "fast",number(shortCount(stock.fast()),stock.fast(),1,0xdceab9,now),
            "rich",number(shortCount(stock.rich()),stock.rich(),2,0xf5d58e,now),
            "recovery",stock.water()==0 ? text.refill("%02d:%02d".formatted(seconds/60,seconds%60)) : Component.empty()));
    }

    private Component number(String value,int quantity,int index,int color,long now) {
        return Component.text(value,TextColor.color(now<highlights[index]?0xffffff:quantity==0?0x99a197:color));
    }
    private static String shortCount(int n) {
        if (n>=1_000_000) return n/1_000_000+"M";
        return n>=10_000 ? n/1_000+"k" : Integer.toString(n);
    }
    public void hide(Player player) {
        previous=null;
        java.util.Arrays.fill(highlights,0);
        renderer.remove(player);
    }
}
