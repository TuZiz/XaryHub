Add-Type -AssemblyName System.Drawing
$bmp=New-Object Drawing.Bitmap 1200,660
$g=[Drawing.Graphics]::FromImage($bmp)
$g.Clear([Drawing.ColorTranslator]::FromHtml('#131B20'))
$g.TextRenderingHint=[Drawing.Text.TextRenderingHint]::SingleBitPerPixelGridFit
$fonts=New-Object Drawing.Text.PrivateFontCollection
$fonts.AddFontFile('C:/Users/32633/Desktop/leaf/plugins/Xerr/core/assets/font/ttf/fusion_pixel.ttf')
$font=New-Object Drawing.Font($fonts.Families[0],20,[Drawing.FontStyle]::Regular,[Drawing.GraphicsUnit]::Pixel)
$label=New-Object Drawing.Font('Microsoft YaHei',18,[Drawing.FontStyle]::Regular,[Drawing.GraphicsUnit]::Pixel)
function Text($x,$y,$value,$color,$f=$font) {
 $b=New-Object Drawing.SolidBrush([Drawing.ColorTranslator]::FromHtml($color))
 $g.DrawString($value,$f,$b,[single]$x,[single]$y)
 $b.Dispose()
}
Text 36 22 '旧 Quest 完整分区 · 静态预览' '#DCE6EF' $label
Text 636 22 '菜园专属底板 · 静态预览' '#DCE6EF' $label
$brush=New-Object Drawing.SolidBrush([Drawing.ColorTranslator]::FromHtml('#3E5144'))
$g.FillRectangle($brush,28,68,544,500)
$g.FillRectangle($brush,628,68,544,500)
$brush.Dispose()
$panel=[Drawing.Image]::FromFile('C:/Users/32633/Desktop/leaf/plugins/Xerr/core/assets/image/quest/star/textures/tracker.png')
$g.InterpolationMode=[Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
$g.PixelOffsetMode=[Drawing.Drawing2D.PixelOffsetMode]::Half
$g.DrawImage($panel,252,84,312,388)
$garden=[Drawing.Image]::FromFile('D:/codex/XaryHub/deployment/Xerr/core/assets/image/xaryhub/garden/textures/panel.png')
$g.DrawImage($garden,852,84,312,388)
Text 272 104 '主线任务 · 空岛' '#89F7FE'
Text 272 132 '第一章 · 星海初醒' '#A5B8CF'
Text 272 176 '自动化初体验' '#FFE09B'
Text 272 204 '目标：通过物流核心自动入库' '#D2E7F2'
Text 272 228 '16 个资源' '#89F7FE'
Text 272 276 '进度：1 / 16' '#65E6FF'
Text 272 320 '支线任务 · 空岛' '#FFE09B'
Text 272 348 '更多的资源' '#FFE09B'
Text 272 380 '目标：放置并查看' '#D2E7F2'
Text 272 404 '木材/铁生成器 信息面板' '#89F7FE'
Text 272 440 '进度：0 / 1' '#65E6FF'
Text 884 132 '菜园引导' '#BADC87'
Text 884 204 '菜园：示例玩家' '#D2E7F2'
Text 884 228 '已种：2 / 4 格' '#65E6FF'
Text 884 348 '当前指引' '#FFE09B'
Text 884 380 '右键采收成熟作物' '#ECF0DC'
Text 884 404 '2 株' '#FFE1A1'
$garden.Dispose()
Text 36 590 '保留主支线独立目标区和进度位置' '#A9BBCB' $label
Text 636 590 '生图底板 · 半透明正文区 · 动态文字' '#A9BBCB' $label
Text 36 624 '静态示意 · 菜地数值为示例；字形、缩放和换行以游戏客户端为准' '#8799A9' $label
$bmp.Save('D:/codex/XaryHub/preview/redesigned-hubs.png',[Drawing.Imaging.ImageFormat]::Png)
$panel.Dispose()
$g.Dispose()
$bmp.Dispose()
$font.Dispose()
$label.Dispose()
$fonts.Dispose()
