# 菜园 HUD 素材

以下为早期素材制作记录。当前显示规则以末尾 1.4.0 约定及 README.md 为准。
- 使用内置 imagegen 生成一张无文字、透明外缘的像素风菜园底板。
- 逻辑尺寸 156×194，深绿内底、鼠尾草绿与麦金色边线、右上角白萝卜。
- 保留原图 design/garden/panel-original.png。运行导出 deployment/Xerr/core/assets/image/xaryhub/garden/textures/panel.png。
- 导出采用最近邻缩放，深色正文区 alpha=155，文字由 Xerr 动态渲染。
- 已目视检查原图。游戏内观感等待真人验收。

- 最新反馈：所有文字向内收，采用与 Quest 相同字号和常规字重，标题“菜园引导”，弱标签与亮数值；原图与导出已目视检查。
- Paper/Canvas 实际协议已验证底板字形；隔离服 Xerr 生成包与 CE 合并包的底板逐像素 RGBA 一致。正式服待重启与资源包重建。

## 1.4.0 当前显示约定
- 菜园面板沿用服内现有锚点与纵向位置，上移版静态预览已被用户否定。
- 自家与公共道路显示“我的菜园”，邻居地块显示园主名。正文由 FarmOverview 和 hubs/farm.yml 的 overview 模板生成。
- 底边 y=189 至 193 已清理零散黑点，修正版位于 src/main/resources 与 deployment 的相同资产路径。
- 左下角沿用 NextDoorFarm 三个图标，绘制由 XaryHub ToolBelt 接管。
- 2026-11-19 双协议玩家已验证自家、访客与农具 HUD 载荷，正式客户端最终外观待验收。

养护工具二版。左下角水壶图标从田间绿釉水壶实模的 Blockbench 视图缩绘为 16×16 透明像素图，Xerr 字形高度为 12。

## 左上角任务指引

- 在现有菜园截图上预览左上角的任务栏，并为正式布局增加奖励或解锁行。
- 采用细麦色与深橄榄色阶梯边框，半透明深绿内底。底板无文字，任务名称、目标、进度和奖励由 Xerr 渲染。
- 原图为 `design/garden/guide-panel-original.png`。运行导出为 `deployment/Xerr/core/assets/image/xaryhub/guide/textures/panel.png`，172×49，中央 alpha 为 200，外部透明。三行字号和坐标沿用原布局，增加的 6 个 GUI 像素用于底部留白。
