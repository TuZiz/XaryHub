package ym.xaryhub.runtime;

import java.util.LinkedHashMap;
import java.util.Map;
import java.lang.reflect.Method;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import ym.xaryhub.config.HubDefinition;
import ym.xaryhub.render.HudLayout;
import ym.xaryhub.render.XerrHudRenderer;

/** Configured MiniMessage text/images; PlaceholderAPI is optional and resolved once. */
public final class TemplateHubSource implements HubSource {
    private final XerrHudRenderer renderer;
    private final Map<String,String> templates;
    private final Method placeholders;
    public TemplateHubSource(HudLayout layout,Map<String,String> templates,Plugin papi) {
        renderer=XerrHudRenderer.sidebar(layout);this.templates=Map.copyOf(templates);
        try { placeholders=papi==null?null:Class.forName("me.clip.placeholderapi.PlaceholderAPI",true,papi.getClass().getClassLoader())
            .getMethod("setPlaceholders",org.bukkit.OfflinePlayer.class,String.class); }
        catch (ReflectiveOperationException error) { throw new IllegalStateException("PlaceholderAPI setPlaceholders(OfflinePlayer,String)",error); }
    }
    @Override public boolean refresh(Player player,Runnable beforeShow) {
        var fields=new LinkedHashMap<String,Component>();
        templates.forEach((key,text) -> {
            String expanded=text;
            if (placeholders!=null) {
                try { expanded=(String)placeholders.invoke(null,player,text); }
                catch (ReflectiveOperationException error) { throw new IllegalStateException("PlaceholderAPI field="+key,error); }
            }
            fields.put(key,MiniMessage.miniMessage().deserialize(expanded,
                Placeholder.unparsed("player",player.getName()),
                Placeholder.unparsed("world",player.getWorld().getName()))
                .decoration(TextDecoration.ITALIC,false));
        });
        fields.replaceAll((key,value) -> nonItalic(value));
        beforeShow.run();
        renderer.components(player,fields);
        return true;
    }
    @Override public void hide(Player player) { renderer.remove(player); }
    private static Component nonItalic(Component component) {
        return component.decoration(TextDecoration.ITALIC,false)
            .children(component.children().stream().map(TemplateHubSource::nonItalic).toList());
    }
}
