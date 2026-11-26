package ym.xaryhub.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/** IO executor only. Missing/disabled hubs never create or load built-in examples. */
public record HubCatalog(List<HubDefinition> hubs) {
    public HubCatalog { hubs=List.copyOf(hubs); }
    public static HubCatalog read(Path root,Consumer<String> diagnostics) throws Exception {
        int interval=20;
        Path config=root.resolve("config.yml");
        if (Files.exists(config)) {
            var yaml=HubFiles.read(config);
            if (!HubFiles.bool(yaml,"enabled",true)) return new HubCatalog(List.of());
            interval=HubFiles.integer(yaml,"refresh-ticks",20,1,1200);
        }
        Path directory=root.resolve("hubs");
        if (!Files.isDirectory(directory)) return new HubCatalog(List.of());
        var result=new ArrayList<HubDefinition>();
        try (var files=Files.list(directory)) {
            for (Path file:files.sorted().toList()) {
                if (!Files.isRegularFile(file) || !file.getFileName().toString().endsWith(".yml")) continue;
                try {
                    var yaml=HubFiles.read(file);
                    if (!HubFiles.bool(yaml,"enabled",false)) continue;
                    String id=file.getFileName().toString().replaceFirst("\\.yml$","");
                    if (!id.matches("[a-z0-9_-]+")) throw new IllegalArgumentException("invalid hub filename");
                    result.add(HubDefinition.parse(id,yaml,interval));
                } catch (Exception error) {
                    diagnostics.accept("Hub disabled: "+file+" | "+error.getMessage());
                }
            }
        }
        result.sort(Comparator.comparingInt(HubDefinition::priority).reversed().thenComparing(HubDefinition::id));
        return new HubCatalog(result);
    }
}