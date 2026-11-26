# XaryHub 1.5.3

XaryHub 是基于 Xerr 2.3.0 的可配置场景 HUD。默认空载：没有手工启用的 Hub 就不创建玩家会话、注册显示监听器或启动刷新任务，不自动安装配置、贴图、字体、菜园或任务面板。

Java 25，Maven，Paper 26.2 API 编译，面向 Paper / Folia 26.2～26.3。Xerr 是唯一运行必需依赖；NextDoorFarm、Quest、PlaceholderAPI 均为可选依赖。只有明确启用对应数据源并且依赖可用时才接入。

## 构建与交付

执行 mvn clean package，产物为 target/XaryHub-1.5.3.jar。编译使用 NextDoorFarm 0.4.40、Quest 和 Xerr 本地依赖，均不打包进最终 JAR。运行时无需安装菜园或任务插件。

最终 JAR 只包含插件代码与 plugin.yml 等构建元数据，不包含 config.yml、hubs、xerr-assets、xerr-layout、PNG 或 TTF。源码中的旧面板与 design 为历史参考，全部不进入交付 JAR。leaf 当前安装版本不会被本轮 Foila 部署替换。

本轮用户要求仅向本地 foila 和云端 Foila 添加 JAR，不安装任何 Hub。Xerr 原 JAR 不修改，示例显示资源与布局按两端现状备份清理，基础关闭设置单独记录。上传不代表已重启、加载或完成资源包分发。

## 配置入口

所有配置均由管理员按需要手工创建，修改后下次正常启动生效；不提供热加载命令。不会覆盖、迁移或重写已有文件和注释。

- plugins/XaryHub/config.yml 为可选全局配置，schema-version 为1或2，支持 enabled 与 refresh-ticks。全局 enabled:false 时不扫描 Hub。刷新间隔范围1～1200 tick，默认20。
- plugins/XaryHub/hubs/<id>.yml 每文件定义一个 Hub。只有 enabled:true 才加载；省略 enabled 的旧面板也保持关闭。schema-version 支持1或2。
- examples/config.yml 和 examples/hubs/sidebar.yml 仅为仓库内示例，不自动安装，也不打包进 JAR。
- 单个文件无效时日志指出文件和原因，只停用该 Hub。全局配置无效时不启动任何 Hub。
- 不扫描旧根目录 farm.yml / quest.yml，不从 JAR 提取缺失文件，不自动启用已有菜园或任务配置。

## 每个 Hub 的设置

| 字段 | 行为 |
| --- | --- |
| enabled | 必须明确为 true；缺省关闭 |
| type | layout、farm 或 quest |
| refresh-ticks | 此 Hub 的刷新间隔，覆盖全局默认值 |
| priority | -10000～10000，数值较大优先，同值按文件名排序 |
| permission | 空字符串不增加额外权限；基础入口始终为 xaryhub.use |
| worlds | 世界白名单，省略表示不限世界 |
| excluded-worlds | 世界黑名单 |
| require-resource-pack | 默认 true，玩家加载资源包后显示 |
| hide-when-dead | 默认 true，死亡时隐藏 |
| hide-in-inventory | 默认 true，打开容器时隐藏 |

同一玩家显示最高优先级且满足条件、有可用内容的 Hub。菜园数据源不在菜园场景时会让出位置。每个源按自身间隔刷新；出错记录文件与玩家上下文并暂缓60秒，避免刷屏。退出、换世界、资源包状态变化和插件禁用会清理对应显示与会话。

## 图文内容与位置

layout 类型使用 elements.<id> 定义元素。文字用 text，图片用 image.namespace / image.basename / image.id，两者只能选一个。元素支持 enabled、x、y、layer、anchor-x、anchor-y。

hud.anchor-x / anchor-y 为0～100的屏幕锚点，hud.x / hud.y 为整体偏移，x/y 范围-2048～2048。hud.font 指定 Xerr 字体ID。hud.width 范围1～256，仅控制菜园引导模式的行换行；普通图文元素逐项定位。Xerr 的负Y坐标向屏幕下方移动，不能按网页坐标理解。

text 支持 MiniMessage RGB 和安全的 <player> / <world> 文本占位符。安装并启用 PlaceholderAPI 后可使用它的占位符。内容、配色和位置全部来自对应 Hub 文件，没有固定面板或标题。最终文字会统一取消斜体。

必须自行提供所引用的 Xerr 字体与图片。启用后的布局会登记字体/图片坐标；资源或坐标变更后需要重新生成 Xerr 资源包，并按服务器的 CraftEngine 合并与分发流程发布。XaryHub 不自动修改 CE、不生成字体文件、不拷贝或发布资源包。

## 可选菜园与任务数据源

type:farm 使用既有 FarmOverview、FieldText 和 NextDoorFarm.fieldGuide() 只读投影。保留原 farm.yml 的 title、garden-lines、area-lines、text 和 overview 文案；只有该文件明确 enabled:true 且安装 NextDoorFarm 才启用。农具栏还需 tools.enabled:true。

菜园 Hub 的 `tutorial.enabled` 控制独立的左上角任务栏。开启后需 NextDoorFarm 0.4.40 及 `deployment/Xerr/core/assets/image/xaryhub/guide` 内的外置资源。位置和字体见 `hubs/farm.yml` 的 `tutorial`，任务条件、奖励和三行文案统一配置在 `plugins/NextDoorFarm/tutorial.yml`。切换到他人地块、离开菜园或完成最后一个目标后收起。

type:quest 使用 Quest.sidebarData() 只读投影，保留旧 quest.yml 的 text / color-map；只有明确启用且安装 Quest 才启用。可选依赖缺失时只停用该 Hub，普通图文 Hub 与空载启动不受影响。

两种数据源支持 hud.x / y / anchor-x / anchor-y / font / width。hud.elements.<id> 可覆盖对应文字或底板的 enabled、x、y、layer、anchor-x、anchor-y；底板可覆盖 image.namespace / basename / id。菜园的 title、line0～line6、value0～value6、panel，以及任务各投影字段，沿用既有名称。

tools 支持 anchor-x / anchor-y、font、namespace / basename，water / fast / rich 各自的 x / y / image，数字偏移 count-offset-x / count-offset-y，以及 recovery.x / y。开启前需自行提供相关字体与图片。

## 调度与验证

文件读取和 YAML 解析由独立 IO executor 执行，结果发布后只读使用。玩家场景检查、权限、数据源采样与绘制在该玩家的实体调度器执行，调度通过 SchedulerAdapter。空载不创建实体任务。禁用会停止配置加载、注销监听器、取消会话任务并撤销自己持有的 Xerr 槽位。

验证脚本 verification/run-checks.py 使用匹配依赖检查空载不创建文件、旧 Hub 缺省关闭、单文件故障隔离、优先级、全局/单项刷新配置、布局坐标和移除 NextDoorFarm/Quest 后的核心类链接，并审查最终 JAR 内容。正式 Folia 26.3 运行与自定义 Hub 的客户端观感仍需后续实际验收，本轮不启动游戏或重启实例。
