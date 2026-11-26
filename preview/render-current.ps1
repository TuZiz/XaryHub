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
Text 36 22 '当前实现预览 · 普通任务' '#DCE6EF' $label
Text 636 22 '当前实现预览 · 菜地引导' '#DCE6EF' $label
$brush=New-Object Drawing.SolidBrush([Drawing.ColorTranslator]::FromHtml('#3E5144'))
$g.FillRectangle($brush,28,68,544,500)
$g.FillRectangle($brush,628,68,544,500)
$brush.Dispose()
$panel=[Drawing.Image]::FromFile('C:/Users/32633/Desktop/leaf/plugins/Xerr/core/assets/image/quest/star/textures/tracker.png')
$g.InterpolationMode=[Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
$g.PixelOffsetMode=[Drawing.Drawing2D.PixelOffsetMode]::Half
$g.DrawImage($panel,252,84,312,388)
Text 272 104 '冒 险 手 记' '#A8CFFF'
Text 272 132 '◆ 主线　已完成' '#B2D99C'
Text 272 188 '◇ 支线　已完成' '#B2D99C'
Text 800 104 '田 间 手 记' '#D6DB99'
Text 800 132 '菜园  示例玩家' '#F4E8CD'
Text 800 176 '已种  2 / 4 格' '#FFF0B5'
Text 800 232 '◆  当前指引' '#E5BF74'
Text 800 256 '右键采收成熟作物' '#ECF0DC'
Text 800 280 '  2 株' '#FFE1A1'
Text 36 590 '已有 Quest 半透明底板' '#A9BBCB' $label
Text 636 590 '当前仅文字排版，尚未制作菜地专属底板' '#A9BBCB' $label
Text 36 624 '静态示意 · 菜地数值为示例；字形、缩放和换行以游戏客户端为准' '#8799A9' $label
$bmp.Save('D:/codex/XaryHub/preview/current-hubs.png',[Drawing.Imaging.ImageFormat]::Png)
$panel.Dispose()
$g.Dispose()
$bmp.Dispose()
$font.Dispose()
$label.Dispose()
$fonts.Dispose()
