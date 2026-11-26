package ym.xaryhub.render;

import com.hiusers.xerr.api.entity.base.ElementImageEntity;
import com.hiusers.xerr.api.entity.base.OptionEntity;
import com.hiusers.xerr.api.entity.layout.GuiAnchor;
import com.hiusers.xerr.api.entity.layout.LayoutEntity;
import com.hiusers.xerr.api.entity.layout.LayoutEntityElement;
import java.util.LinkedHashMap;
import org.bukkit.configuration.file.YamlConfiguration;
import ym.xaryhub.config.HubFiles;

/** Xerr native geometry. Each element may override position, anchor, layer and visibility. */
public record HudLayout(String slot,LayoutEntity layout,int width) {
    public static HudLayout template(YamlConfiguration yaml,String id) {
        var section=yaml.getConfigurationSection("elements");
        if (section==null || section.getKeys(false).isEmpty())
            throw new IllegalArgumentException("elements requires at least one text or image element");
        var result=new LinkedHashMap<String,LayoutEntityElement>();
        for (String key:section.getKeys(false)) {
            if (!key.matches("[a-zA-Z0-9_-]+")) throw new IllegalArgumentException("elements."+key+" invalid ID");
            String path="elements."+key;
            if (!HubFiles.bool(yaml,path+".enabled",true)) continue;
            boolean text=yaml.isString(path+".text");
            ElementImageEntity image=null;
            if (yaml.contains(path+".image")) image=new ElementImageEntity(
                required(yaml,path+".image.namespace"),required(yaml,path+".image.basename"),required(yaml,path+".image.id"));
            if (text==(image!=null)) throw new IllegalArgumentException(path+" requires exactly one of text/image");
            var anchor=new GuiAnchor(num(yaml,path+".anchor-x",num(yaml,"hud.anchor-x",100,0,100),0,100),
                num(yaml,path+".anchor-y",num(yaml,"hud.anchor-y",0,0,100),0,100));
            result.put(key,element(anchor,num(yaml,"hud.x",0,-2048,2048)+num(yaml,path+".x",0,-2048,2048),
                num(yaml,"hud.y",0,-2048,2048)+num(yaml,path+".y",0,-2048,2048),
                num(yaml,path+".layer",20,-1000,1000),text?"{{ get "+key+" }}":null,image));
        }
        if (result.isEmpty()) throw new IllegalArgumentException("elements has no enabled elements");
        return finish(yaml,"xaryhub:"+id,result,"pixel");
    }
    public static HudLayout create(YamlConfiguration yaml,boolean farm,String id) {
        var result=new LinkedHashMap<String,LayoutEntityElement>();
        int x=num(yaml,"hud.x",-158,-2048,2048);
        GuiAnchor anchor=new GuiAnchor(num(yaml,"hud.anchor-x",100,0,100),num(yaml,"hud.anchor-y",0,0,100));
        add(yaml,result,"panel",anchor,x,-32,0,null,
            new ElementImageEntity(farm?"xaryhub":"quest",farm?"garden":"star",farm?"panel":"tracker"));
        if (farm) {
            add(yaml,result,"title",anchor,x+16,-56,20,"{{ get title }}",null);
            int[] rows={-92,-104,-116,-150,-164,-180,-192};
            for (int i=0;i<rows.length;i++) {
                add(yaml,result,"line"+i,anchor,x+16,rows[i],20,"{{ get line"+i+" }}",null);
                add(yaml,result,"value"+i,anchor,x+84,rows[i],20,"{{ get value"+i+" }}",null);
            }
        } else {
            int[] rows={-42,-56,-78,-92,-104,-116,-128,-150,-164,-180,-192,-210};
            String[] keys={"category","chapter","task","objective-1","objective-2","objective-3","progress-text",
                "side-category","side-task","side-objective-1","side-objective-2","side-progress-text"};
            for (int i=0;i<keys.length;i++) add(yaml,result,keys[i],anchor,x+10,rows[i],20,"{{ get "+keys[i]+" }}",null);
        }
        return finish(yaml,"xaryhub:"+id,result,"quest_sidebar");
    }
    public static HudLayout tools(YamlConfiguration yaml,String id) {
        var result=new LinkedHashMap<String,LayoutEntityElement>();
        GuiAnchor anchor=new GuiAnchor(num(yaml,"tools.anchor-x",0,0,100),num(yaml,"tools.anchor-y",100,0,100));
        String[] icons={"water","fast","rich"};int[] xs={8,51,87};
        for (int i=0;i<icons.length;i++) {
            String key=icons[i];
            int x=num(yaml,"tools."+key+".x",xs[i],-2048,2048);
            int y=num(yaml,"tools."+key+".y",37,-2048,2048);
            result.put(key,element(anchor,x,y,20,null,new ElementImageEntity(
                yaml.getString("tools.namespace","nextdoorfarm"),yaml.getString("tools.basename","tools"),yaml.getString("tools."+key+".image",key))));
            result.put(key+"Count",element(anchor,x+num(yaml,"tools.count-offset-x",14,-256,256),
                y+num(yaml,"tools.count-offset-y",-1,-256,256),30,"{{ get "+key+" }}",null));
        }
        result.put("recovery",element(anchor,num(yaml,"tools.recovery.x",124,-2048,2048),num(yaml,"tools.recovery.y",36,-2048,2048),30,"{{ get recovery }}",null));
        String slot="xaryhub:"+id+":tools";
        return new HudLayout(slot,new LayoutEntity(slot,result,new OptionEntity(yaml.getString("tools.font","pixel"),null)),26);
    }
    public static HudLayout farmGuide(YamlConfiguration yaml,String id) {
        var elements = new LinkedHashMap<String,LayoutEntityElement>();
        var anchor = new GuiAnchor(0,0);
        int x = num(yaml,"tutorial.x",8,-2048,2048);
        int y = num(yaml,"tutorial.y",-9,-2048,2048);
        elements.put("panel",element(anchor,x,y,0,null,new ElementImageEntity("xaryhub","guide","panel")));
        elements.put("goal-title",element(anchor,x+8,y-7,20,"{{ get goal-title }}",null));
        elements.put("goal-action",element(anchor,x+8,y-19,20,"{{ get goal-action }}",null));
        elements.put("goal-benefit",element(anchor,x+8,y-31,20,"{{ get goal-benefit }}",null));
        String slot = "xaryhub:" + id + ":tutorial";
        return new HudLayout(slot,new LayoutEntity(slot,elements,
            new OptionEntity(yaml.getString("tutorial.font","quest_sidebar"),null)),26);
    }

    private static void add(YamlConfiguration yaml,LinkedHashMap<String,LayoutEntityElement> result,String key,
            GuiAnchor anchor,int x,int y,int layer,String text,ElementImageEntity image) {
        String path="hud.elements."+key;
        if (!HubFiles.bool(yaml,path+".enabled",true)) return;
        if (image!=null) image=new ElementImageEntity(yaml.getString(path+".image.namespace",image.getNamespace()),
            yaml.getString(path+".image.basename",image.getBasename()),yaml.getString(path+".image.id",image.getId()));
        result.put(key,element(new GuiAnchor(num(yaml,path+".anchor-x",(int)anchor.getX(),0,100),num(yaml,path+".anchor-y",(int)anchor.getY(),0,100)),
            num(yaml,path+".x",x,-2048,2048),num(yaml,path+".y",y,-2048,2048)+num(yaml,"hud.y",0,-2048,2048),
            num(yaml,path+".layer",layer,-1000,1000),text,image));
    }
    private static HudLayout finish(YamlConfiguration yaml,String slot,LinkedHashMap<String,LayoutEntityElement> elements,String font) {
        return new HudLayout(slot,new LayoutEntity(slot,elements,new OptionEntity(yaml.getString("hud.font",font),null)),
            num(yaml,"hud.width",26,1,256));
    }
    private static int num(YamlConfiguration yaml,String path,int fallback,int min,int max) {
        return HubFiles.integer(yaml,path,fallback,min,max);
    }
    private static String required(YamlConfiguration yaml,String path) {
        if (!yaml.isString(path) || yaml.getString(path).isBlank()) throw new IllegalArgumentException(path+" requires text");
        return yaml.getString(path);
    }
    private static LayoutEntityElement element(GuiAnchor anchor,int x,int y,int layer,String text,ElementImageEntity image) {
        return new LayoutEntityElement(anchor,layer,true,null,x,y,null,text,null,null,null,image,null,null,null,null,null,null);
    }
}
