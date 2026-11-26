package ym.xaryhub.config;

import java.nio.file.Files;
import java.nio.file.Path;
import org.bukkit.configuration.file.YamlConfiguration;

/** IO executor only. No extraction, configuration saving or implicit migrations. */
public final class HubFiles {
    private HubFiles() {}
    public static YamlConfiguration read(Path file) throws Exception {
        var yaml=new YamlConfiguration();
        yaml.loadFromString(Files.readString(file));
        int schema=yaml.getInt("schema-version",0);
        if (schema!=1 && schema!=2) throw new IllegalArgumentException(file+" schema-version="+yaml.get("schema-version")+" expected 1 or 2");
        return yaml;
    }
    public static int integer(YamlConfiguration yaml,String path,int fallback,int min,int max) {
        if (!yaml.contains(path)) return fallback;
        if (!yaml.isInt(path) || yaml.getInt(path)<min || yaml.getInt(path)>max)
            throw new IllegalArgumentException(path+"="+yaml.get(path)+" expected integer "+min+".."+max);
        return yaml.getInt(path);
    }
    public static boolean bool(YamlConfiguration yaml,String path,boolean fallback) {
        if (!yaml.contains(path)) return fallback;
        if (!yaml.isBoolean(path)) throw new IllegalArgumentException(path+"="+yaml.get(path)+" expected boolean");
        return yaml.getBoolean(path);
    }
}