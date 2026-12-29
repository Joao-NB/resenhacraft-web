"""Build the original small bitmap-inspired Resenha display typeface."""
from fontTools.fontBuilder import FontBuilder
from fontTools.pens.ttGlyphPen import TTGlyphPen

patterns = {
 'A':'01110/11011/11011/11111/11011/11011/11011',
 'B':'11110/11011/11011/11110/11011/11011/11110',
 'C':'01111/11000/11000/11000/11000/11000/01111',
 'D':'11110/11011/11011/11011/11011/11011/11110',
 'E':'11111/11000/11000/11110/11000/11000/11111',
 'F':'11111/11000/11000/11110/11000/11000/11000',
 'G':'01111/11000/11000/11011/11011/11011/01111',
 'H':'11011/11011/11011/11111/11011/11011/11011',
 'I':'111/010/010/010/010/010/111',
 'J':'00111/00011/00011/00011/11011/11011/01110',
 'K':'11011/11011/11110/11100/11110/11011/11011',
 'L':'11000/11000/11000/11000/11000/11000/11111',
 'M':'11011/11111/11111/11011/11011/11011/11011',
 'N':'11011/11111/11111/11111/11011/11011/11011',
 'O':'01110/11011/11011/11011/11011/11011/01110',
 'P':'11110/11011/11011/11110/11000/11000/11000',
 'Q':'01110/11011/11011/11011/11111/01110/00011',
 'R':'11110/11011/11011/11110/11100/11010/11011',
 'S':'01111/11000/11000/01110/00011/00011/11110',
 'T':'11111/00100/00100/00100/00100/00100/00100',
 'U':'11011/11011/11011/11011/11011/11011/01110',
 'V':'11011/11011/11011/11011/11011/01110/00100',
 'W':'11011/11011/11011/11011/11111/11111/01010',
 'X':'11011/11011/01110/00100/01110/11011/11011',
 'Y':'11011/11011/01110/00100/00100/00100/00100',
 'Z':'11111/00011/00110/01100/11000/11000/11111',
 '0':'01110/11011/11011/11011/11011/11011/01110',
 '1':'010/110/010/010/010/010/111',
 '2':'11110/00011/00011/01110/11000/11000/11111',
 '3':'11110/00011/00011/01110/00011/00011/11110',
 '4':'11011/11011/11011/11111/00011/00011/00011',
 '5':'11111/11000/11000/11110/00011/00011/11110',
 '6':'01111/11000/11000/11110/11011/11011/01110',
 '7':'11111/00011/00110/00110/01100/01100/01100',
 '8':'01110/11011/11011/01110/11011/11011/01110',
 '9':'01110/11011/11011/01111/00011/00011/11110',
}
# Each glyph is a grid of unrounded pixels; the wordmark is original.
patterns['N']='11001/11101/11101/11011/11011/11011/11001'
patterns['M']='11011/11111/11111/11011/11011/11011/11011'
glyphs={}; metrics={}; cmap={}
p=TTGlyphPen(None); glyphs['.notdef']=p.glyph();metrics['.notdef']=(600,0)
p=TTGlyphPen(None); glyphs['space']=p.glyph();metrics['space']=(340,0);cmap[32]='space'
for ch, rows in patterns.items():
    p=TTGlyphPen(None); rows=rows.split('/'); w=len(rows[0]); unit=100
    # Draw each horizontal run as a rectangle, preserving square block edges.
    for y,row in enumerate(rows):
        i=0
        while i<w:
            if row[i]=='0': i+=1; continue
            j=i
            while j<w and row[j]=='1': j+=1
            x0,x1=i*unit+18,j*unit+18; y0,y1=(6-y)*unit,(7-y)*unit
            p.moveTo((x0,y0));p.lineTo((x0,y1));p.lineTo((x1,y1));p.lineTo((x1,y0));p.closePath();i=j
    name='u%04X'%ord(ch); glyphs[name]=p.glyph(); metrics[name]=((w+1)*unit,18);cmap[ord(ch)]=name
    if ch.isalpha(): cmap[ord(ch.lower())]=name
fb=FontBuilder(1000,isTTF=True);fb.setupGlyphOrder(list(glyphs));fb.setupCharacterMap(cmap);fb.setupGlyf(glyphs);fb.setupHorizontalMetrics(metrics);fb.setupHorizontalHeader(ascent=790,descent=-150)
fb.setupNameTable({'familyName':'Resenha Pixel','styleName':'Regular','uniqueFontIdentifier':'ResenhaPixel-1','fullName':'Resenha Pixel','psName':'ResenhaPixel-Regular','version':'Version 1.0'})
fb.setupOS2(sTypoAscender=790,sTypoDescender=-150,usWinAscent=790,usWinDescent=150);fb.setupPost();fb.setupMaxp();fb.save('public/assets/resenha-pixel.ttf')
