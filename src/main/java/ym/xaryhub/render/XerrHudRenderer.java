package ym.xaryhub.render;

import com.google.gson.JsonParser;
import com.hiusers.xerr.api.builder.ComponentBuilder;
import com.hiusers.xerr.api.container.BossbarHudRenderer;
import com.hiusers.xerr.api.font.PositionedText;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;

/** Per-player Xerr slot. Calls are confined to the player's owning scheduler. */
public final class XerrHudRenderer {
    private static final LegacyComponentSerializer RGB = LegacyComponentSerializer.builder()
        .hexColors().useUnusualXRepeatedCharacterHexFormat().build();
    // The other buildRaw overload refers to a TabooLib class injected at runtime.
    private static final java.lang.reflect.Method BUILD_RAW = stringBuilderMethod();
    private static java.lang.reflect.Method stringBuilderMethod() {
        try { return ComponentBuilder.class.getMethod("buildRaw",String.class); }
        catch (NoSuchMethodException error) { throw new IllegalStateException("Xerr 2.3 buildRaw(String)",error); }
    }
    private static String raw(String source) {
        try { return (String) BUILD_RAW.invoke(ComponentBuilder.INSTANCE,source); }
        catch (ReflectiveOperationException error) { throw new IllegalStateException("Xerr HUD buildRaw",error); }
    }
    private final HudLayout hud;
    private final String slot;
    private Map<String,String> previous;
    public XerrHudRenderer(HudLayout hud) { this(hud,hud.slot()); }
    private XerrHudRenderer(HudLayout hud,String slot) { this.hud=hud;this.slot=slot; }
    public static XerrHudRenderer sidebar(HudLayout hud) {
        // Xerr composes every occupied slot. Selectable hubs share one slot even during a switch.
        return new XerrHudRenderer(hud,"xaryhub:sidebar");
    }

    public void show(Player player, Component title, List<Component> lines) {
        var fields = new HashMap<String,String>();
        fields.put("title", RGB.serialize(title));
        var wrapped = HudLines.wrap(lines,hud.width());
        for (int i=0; i<11; i++) fields.put("line"+i,i<wrapped.size() ? RGB.serialize(wrapped.get(i)) : "");
        for (int i=0; i<7; i++) fields.put("value"+i,"");
        submit(player, fields);
    }

    public void components(Player player, Map<String,Component> values) {
        var fields = new HashMap<String,String>();
        values.forEach((name,value) -> fields.put(name,RGB.serialize(value)));
        submit(player,fields);
    }

    public void submit(Player player,Map<String,String> fields) {
        var renderer = BossbarHudRenderer.INSTANCE;
        if (fields.equals(previous) && renderer.getBossbarContext(player).getComponents().containsKey(slot)) return;
        String source = hud.layout().buildComponentString(player,fields,true,"bossbar:"+slot);
        String positioned = PositionedText.INSTANCE.render(JsonParser.parseString(raw(source)),Map.of(),255,0);
        renderer.appendLayoutRaw(player,slot,positioned);
        previous = Map.copyOf(fields);
    }

    public void remove(Player player) {
        if (previous != null) BossbarHudRenderer.INSTANCE.removeLayout(player,slot);
        previous = null;
    }
}
