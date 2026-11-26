import java.nio.file.*;
import java.util.*;
import org.bukkit.configuration.file.YamlConfiguration;
import ym.xaryhub.config.*;
import ym.xaryhub.render.HudLayout;

public class HubConfigurationCheck {
 static int checks;
 static void ok(boolean value,String message) { if(!value)throw new AssertionError(message);checks++; }
 static void write(Path path,String text) throws Exception { Files.createDirectories(path.getParent());Files.writeString(path,text); }
 public static void main(String[] args) throws Exception {
  Path root=Files.createTempDirectory("xaryhub-config-");
  Path absent=root.resolve("not-created");
  var diagnostics=new ArrayList<String>();
  ok(HubCatalog.read(absent,diagnostics::add).hubs().isEmpty(),"fresh install must be empty");
  ok(!Files.exists(absent),"fresh install must not create files");
  write(root.resolve("hubs/old.yml"),"schema-version: 1\ntitle: 'old default'\n");
  ok(HubCatalog.read(root,diagnostics::add).hubs().isEmpty(),"legacy hubs without explicit enabled must stay disabled");
  write(root.resolve("hubs/low.yml"),"schema-version: 2\nenabled: true\ntype: layout\npriority: 1\nrefresh-ticks: 30\nworlds:\n  - world\npermission: 'sample.view'\nelements:\n  label:\n    text: '<#D8E3EF><player>'\n    x: 9\n    y: -70\n");
  write(root.resolve("hubs/high.yml"),"schema-version: 2\nenabled: true\ntype: layout\npriority: 5\nelements:\n  label:\n    text: '<#D8E3EF>Ready'\n");
  write(root.resolve("hubs/bad.yml"),"schema-version: 2\nenabled: true\ntype: invalid\n");
  write(root.resolve("config.yml"),"schema-version: 2\nrefresh-ticks: 40\n");
  var catalog=HubCatalog.read(root,diagnostics::add);
  ok(catalog.hubs().size()==2,"one invalid hub must not disable other hubs");
  ok(catalog.hubs().get(0).id().equals("high"),"higher priority comes first");
  ok(catalog.hubs().get(0).interval()==40,"global refresh default must apply");
  var low=catalog.hubs().get(1);
  ok(low.interval()==30 && low.permission().equals("sample.view") && low.worlds().equals(List.of("world")),"per-hub settings must apply");
  ok(diagnostics.stream().anyMatch(x -> x.contains("bad.yml") && x.contains("invalid")),"invalid entries must include path and value");
  var layout=HudLayout.template(low.yaml(),low.id());
  ok(layout.slot().equals("xaryhub:low"),"hub slots must be independent");
  // Layout object reflection checks the actual Xerr model, without a running game/server.
  var element=layout.layout().getElements().get("label");
  ok(element.getX()==9 && element.getY()==-70,"configured coordinates must reach Xerr");
  var farmYaml=YamlConfiguration.loadConfiguration(Path.of("src/main/resources/hubs/farm.yml").toFile());
  var farmLayout=HudLayout.farmGuide(farmYaml,"farm");
  var farmElements=farmLayout.layout().getElements();
  ok(farmLayout.slot().equals("xaryhub:farm:tutorial"),"tutorial must own a separate slot");
  ok(farmElements.get("panel").resolvedAnchor().getX()==0 && farmElements.get("panel").getX()==8,"farm tutorial upper-left anchor");
  var reward=farmElements.get("goal-benefit");
  ok(reward.getY()<farmElements.get("goal-action").getY() && reward.getLayer()>farmElements.get("panel").getLayer(),
      "reward row must sit under the task and in front of the panel");
  ok(farmElements.get("panel").getImage().getBasename().equals("guide"),"tutorial uses its own external asset");
  write(root.resolve("config.yml"),"schema-version: 2\nenabled: false\n");
  ok(HubCatalog.read(root,diagnostics::add).hubs().isEmpty(),"global disabled must load no hubs");
  for(String name:List.of("ym.xaryhub.XaryHub","ym.xaryhub.runtime.HubRuntime","ym.xaryhub.runtime.HubSources"))
   ok(Class.forName(name).getDeclaredMethods().length>0,"core must link without optional farm/quest jars: "+name);
  var emptyRuntime=new ym.xaryhub.runtime.HubRuntime(null,null,new HubCatalog(List.of()));
  ok(emptyRuntime.size()==0,"empty runtime must not use a plugin, scheduler or optional integration");
  emptyRuntime.close();
  var condition=new YamlConfiguration();
  condition.loadFromString("schema-version: 2\nenabled: true\npermission: 'sample.view'\nworlds:\n  - world\nhide-in-inventory: false\n");
  var definition=HubDefinition.parse("conditions",condition,20);
  var permissions=new HashSet<String>(List.of("xaryhub.use","sample.view"));
  var state=new HashMap<String,Object>(Map.of("world","world","pack",true,"dead",false));
  org.bukkit.World world=(org.bukkit.World)java.lang.reflect.Proxy.newProxyInstance(HubConfigurationCheck.class.getClassLoader(),new Class[]{org.bukkit.World.class},
   (proxy,method,values) -> method.getName().equals("getName")?state.get("world"):null);
  var saved=new HashMap<org.bukkit.NamespacedKey,Object>();
  var pdc=(org.bukkit.persistence.PersistentDataContainer)java.lang.reflect.Proxy.newProxyInstance(
   HubConfigurationCheck.class.getClassLoader(),new Class[]{org.bukkit.persistence.PersistentDataContainer.class},
   (proxy,method,values) -> {
    var key=(org.bukkit.NamespacedKey)values[0];
    return switch(method.getName()) {
     case "has" -> saved.containsKey(key);
     case "set" -> {saved.put(key,values[2]);yield null;}
     case "remove" -> {saved.remove(key);yield null;}
     default -> throw new AssertionError(method);
    };
   });
  org.bukkit.entity.Player player=(org.bukkit.entity.Player)java.lang.reflect.Proxy.newProxyInstance(HubConfigurationCheck.class.getClassLoader(),new Class[]{org.bukkit.entity.Player.class},
   (proxy,method,values) -> switch(method.getName()) {
    case "hasPermission" -> permissions.contains(values[0]);
    case "getPersistentDataContainer" -> pdc;
    case "hasResourcePack" -> state.get("pack");
    case "isDead" -> state.get("dead");
    case "getWorld" -> world;
    default -> throw new AssertionError("Unexpected player state read: "+method.getName());
   });
  ok(ym.xaryhub.farm.FarmGuidePreference.enabled(player),"existing accounts default to visible");
  ym.xaryhub.farm.FarmGuidePreference.toggle(player);
  ok(saved.isEmpty(),"toggle requires farm permission");
  permissions.add("nextdoorfarm.use");
  ym.xaryhub.farm.FarmGuidePreference.toggle(player);
  ok(!ym.xaryhub.farm.FarmGuidePreference.enabled(player) && saved.size()==1,"toggle persists the opt-out");
  ym.xaryhub.farm.FarmGuidePreference.toggle(player);
  ok(ym.xaryhub.farm.FarmGuidePreference.enabled(player) && saved.isEmpty(),"re-enabled preference clears the opt-out");
  ok(definition.matches(player),"matching hub must show");
  permissions.remove("sample.view");ok(!definition.matches(player),"optional configured permission must gate visibility");
  permissions.add("sample.view");permissions.remove("xaryhub.use");ok(!definition.matches(player),"unified permission must gate visibility");
  permissions.add("xaryhub.use");state.put("world","other");ok(!definition.matches(player),"world allowlist must apply");
  state.put("world","world");state.put("pack",false);ok(!definition.matches(player),"unloaded resource pack must hide hub");
  state.put("pack",true);state.put("dead",true);ok(!definition.matches(player),"death must hide hub");
  try(var files=Files.walk(root)) {
   ok(files.noneMatch(p -> p.getFileName().toString().endsWith(".tmp") || p.toString().contains("xerr-assets")),"loader must not install or rewrite assets");
  }
  System.out.println("PASS "+checks+" configuration, layout and optional-dependency checks. No game/server started.");
 }
}
