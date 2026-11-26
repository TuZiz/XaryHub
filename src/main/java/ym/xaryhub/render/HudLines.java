package ym.xaryhub.render;

import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.Style;

/** Wrap styled hub text in half-width units of the installed quest_sidebar font. */
public final class HudLines {
    private final int width;
    private final List<Component> rows = new ArrayList<>();
    private TextComponent.Builder line = Component.text();
    private int used;
    private HudLines(int width) { this.width=width; }

    public static List<Component> wrap(List<Component> source,int width) {
        var layout = new HudLines(width);
        for (Component row : source) {
            layout.append(row,Style.empty());
            layout.flush();
        }
        if (layout.rows.size()>11) {
            layout.rows.set(10,Component.text("…"));
            return layout.rows.subList(0,11);
        }
        return layout.rows;
    }

    private void append(Component node,Style parent) {
        var style = node.style().merge(parent,Style.Merge.Strategy.IF_ABSENT_ON_TARGET);
        if (node instanceof TextComponent text) {
            var run = new StringBuilder();
            for (int cp : text.content().codePoints().toArray()) {
                int size = cp>255 || cp==183 ? 2 : 1;
                if (cp=='\n' || used+size>width) {
                    line.append(Component.text(run.toString(),style));
                    run.setLength(0);
                    flush();
                }
                if (cp!='\n') { run.appendCodePoint(cp); used+=size; }
            }
            if (!run.isEmpty()) line.append(Component.text(run.toString(),style));
        }
        for (var child : node.children()) append(child,style);
    }
    private void flush() { rows.add(line.build()); line=Component.text(); used=0; }
}
