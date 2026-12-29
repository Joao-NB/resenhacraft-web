"""Render original pixel-art identity and 1200x630 social graphic."""
from PIL import Image, ImageDraw, ImageFont
from pathlib import Path
P=Path("public/assets")
P.mkdir(exist_ok=True)
# The 64px icon is drawn pixel by pixel on a deliberately limited palette.
im=Image.new("RGBA",(64,64),(0,0,0,0)); d=ImageDraw.Draw(im)
def rect(x,y,w,h,c):d.rectangle((x,y,x+w-1,y+h-1),fill=c)
def poly(p,c):d.polygon(p,fill=c)
# Bevelled square frame with stepped corners.
poly([(4,0),(59,0),(59,2),(62,2),(62,5),(63,5),(63,59),(60,59),(60,62),(57,62),(57,63),(6,63),(6,61),(2,61),(2,58),(0,58),(0,5),(2,5),(2,2),(4,2)],"#101c17")
rect(4,3,56,58,"#54724e");rect(6,5,52,54,"#192e29");rect(7,6,50,52,"#283f36")
# A little sunrise and mountain silhouettes.
rect(36,9,7,7,"#dfb976");rect(34,11,11,3,"#dfb976")
poly([(7,27),(18,11),(28,25),(34,17),(43,28),(57,19),(57,40),(7,40)],"#66866e")
poly([(14,17),(18,11),(22,17),(20,16),(18,20),(17,16)],"#c1cfaa")
poly([(7,35),(16,21),(25,34),(32,27),(40,35),(49,22),(57,33),(57,48),(7,48)],"#355b45")
# Spruce silhouettes; square trunk, tiered stepped foliage.
def tree(x,y,s=1):
 rect(x+3*s,y+12*s,2*s,5*s,"#644630")
 poly([(x+3*s,y),(x+5*s,y),(x+5*s,y+4*s),(x+7*s,y+4*s),(x+7*s,y+8*s),(x+9*s,y+8*s),(x+9*s,y+12*s),(x,y+12*s),(x,y+8*s),(x+2*s,y+8*s),(x+2*s,y+4*s),(x+3*s,y+4*s)],"#1c4935")
 rect(x+3*s,y+5*s,2*s,3*s,"#76965b")
tree(8,29);tree(46,31)
# Ground, grass, water and stone bridge.
rect(7,46,50,12,"#70523b");rect(7,44,50,4,"#90ad68");rect(7,48,11,2,"#51633f");rect(47,48,10,2,"#51633f")
poly([(33,44),(43,44),(40,49),(43,58),(17,58),(25,51),(29,50)],"#376f70")
rect(29,53,7,1,"#a1c9a9");rect(20,57,10,1,"#78aca0");rect(36,48,5,1,"#86b3a4")
# Chapel: side nave and steeple, teal shingle roof, warm windows.
rect(25,29,22,17,"#d2bb85");rect(26,30,20,2,"#efe1ab");rect(41,32,5,14,"#a88b61")
poly([(22,29),(25,29),(25,26),(29,26),(29,23),(39,23),(39,26),(43,26),(43,29),(48,29),(48,32),(22,32)],"#294c40")
rect(26,28,17,2,"#65896a");rect(43,29,4,2,"#142f2a")
rect(21,21,13,25,"#d7c493");rect(21,22,2,24,"#eadcb0");rect(31,22,3,24,"#9d8158")
poly([(19,22),(19,19),(21,19),(21,16),(23,16),(23,13),(25,13),(25,10),(28,10),(28,13),(30,13),(30,16),(32,16),(32,19),(35,19),(35,22)],"#284f41")
rect(24,16,5,2,"#7fae79");rect(20,20,13,1,"#abc291")
# Cross and stained glass.
rect(26,5,2,7,"#f3d58a");rect(23,7,8,2,"#f3d58a")
rect(25,25,5,7,"#876343");rect(26,26,3,5,"#ecb864");rect(27,26,1,5,"#fce1a0")
rect(37,35,5,6,"#805c36");rect(38,36,3,4,"#ecc36a")
rect(25,37,7,9,"#58412c");rect(27,37,3,9,"#725332");rect(30,41,1,1,"#e8bd78")
# Bridge cap and texture.
rect(30,45,13,2,"#d9c693");rect(29,47,15,2,"#a48e63");rect(29,49,3,3,"#8b7755");rect(41,49,3,3,"#8b7755");rect(33,49,7,1,"#c8b583")
rect(8,53,3,2,"#ba8f53");rect(50,54,4,2,"#a58050");rect(14,49,2,2,"#dfba76")
# Frame highlight/corner studs.
rect(7,3,50,1,"#c3c786");rect(3,7,1,47,"#8ba96a");rect(60,8,1,48,"#283d2d");rect(6,60,52,1,"#31412d")
im.save(P/"server-icon.png",optimize=True)
im.save(P/"favicon.ico",sizes=[(16,16),(32,32),(48,48),(64,64)],bitmap_format="png")
im.resize((512,512),Image.Resampling.NEAREST).save(P/"resenha-icon-preview.png",optimize=True)
# Social image: designed graphic, intentionally no photoreal/AI artwork.
og=Image.new("RGB",(1200,630),"#14271f"); o=ImageDraw.Draw(og)
def R(x,y,w,h,c):o.rectangle((x,y,x+w-1,y+h-1),fill=c)
# Pixel geometry and a restrained block-grid texture
for y in range(0,630,22):
 for x in range(0,1200,22):
  n=(x//22*37+y//22*19)%13
  if n<3:R(x,y,21,21,["#172c23","#1a3025","#162a21"][n])
R(28,27,1144,576,"#213a2c");R(32,31,1136,568,"#11231a")
# graphic landscape behind the right icon, square stair-stepped silhouette
for i in range(11):
 x=690+i*44; h=[110,154,200,244,288,244,200,154,110,82,56][i]
 R(x,510-h,44,h,"#274237")
for i in range(9):
 x=770+i*44;h=[70,116,160,204,248,204,160,116,70][i]
 R(x,505-h,44,h,"#2f5140")
R(34,544,1132,53,"#20382b")
# Dotted upper detail and image frame.
R(64,66,34,7,"#b8d88c");R(104,66,12,7,"#758f5e")
font=ImageFont.truetype(str(P/"resenha-pixel.ttf"),112)
font2=ImageFont.truetype(str(P/"resenha-pixel.ttf"),115)
def pixtext(pos,s,f,fill):
 x,y=pos
 for dx,dy,c in [(0,12,"#07130d"),(0,8,"#344a32"),(0,4,"#71855a")]:o.text((x+dx,y+dy),s,font=f,fill=c)
 o.text((x,y),s,font=f,fill=fill)
pixtext((56,92),"RES3NHA",font,"#f0ebd1")
pixtext((56,189),"CRAFT",font2,"#b4d98c")
body=ImageFont.truetype("C:/Windows/Fonts/bahnschrift.ttf",35)
small=ImageFont.truetype("C:/Windows/Fonts/bahnschrift.ttf",23)
smallbold=ImageFont.truetype("C:/Windows/Fonts/bahnschrift.ttf",25)
o.text((64,328),"A aventura é nossa.",font=body,fill="#f4ecd4")
o.text((66,391),"Exploração · construção · comunidade",font=small,fill="#aabfa5")
R(66,445,510,2,"#506c4d")
o.text((66,472),"MINECRAFT JAVA 1.21.1  /  NEOFORGE",font=small,fill="#bdcfa8")
# Oversized crisp original pixel emblem
badge=im.resize((384,384),Image.Resampling.NEAREST)
R(765,118,384,384,"#091910")
og.paste(badge,(751,103),badge)
# Minimal bottom URL, no decorative badge
o.text((65,561),"RESENHA REFORMADA",font=smallbold,fill="#b4d98c")
s="res3nhacraft.mcsh.gg"; w=o.textlength(s,font=smallbold);o.text((1138-w,561),s,font=smallbold,fill="#e2d9bc")
og.save(P/"opengraph.jpg",quality=92,optimize=True,subsampling=0)
# make the preview link and server icon usable as top-level files on the site
print([(str(p),Image.open(p).size,p.stat().st_size) for p in (P/"server-icon.png",P/"resenha-icon-preview.png",P/"opengraph.jpg",P/"favicon.ico")])
