"""Draws the wand texture and the logo. Run: python3 art/make_art.py (needs build/lab/hero*.png from the Lab for the logo)."""
from PIL import Image, ImageDraw, ImageFilter
import os, math
P={'.':None,'k':'#2b1a0e','b':'#6b4423','B':'#8f6237','l':'#b98a54','r':'#7a2020','R':'#b23a34','p':'#e0644f','w':'#efe3c4','W':'#cfbb90','d':'#4a2f18','y':'#ffd75e','g':'#4fae45','G':'#357a30'}
ART="""
..........rr....
.........rRRr...
........rRppRr..
.......rRRRRRRr.
......rRRRRRRRRr
......kwwWywwwk.
.......kwwwddk..
......GgwwwddgG.
.....klGggggG...
....kBlkGGGG....
...kBlk.........
..kbBk..........
.kbBk...........
kbbk............
kdk.............
.k..............
""".strip('\n').split('\n')
t=Image.new('RGBA',(16,16))
for y,row in enumerate(ART):
    for x,c in enumerate(row):
        if P[c]: t.putpixel((x,y),tuple(int(P[c][i:i+2],16) for i in (1,3,5))+(255,))
t.save('res/common/assets/villagewand/textures/item/village_wand.png'); t.resize((256,256),0).save('art/wand.png')
if os.path.exists('build/lab/hero.png'):
    N=128 # pixel grid, scaled x8
    bg=Image.new('RGBA',(N,N)); d=ImageDraw.Draw(bg)
    for y in range(N):
        k=int(y/N*9)/9; d.line([(0,y),(N,y)],fill=(int(66+k*96),int(130+k*78),int(214+k*24),255))
    for cx,cy,s in ((22,24,1),(98,16,1),(70,34,0)):
        for a,b,w,h in ((-12,0,24,5),(-7,-4,13,5),(1,-7,9,8)): d.rectangle([cx+a,cy+b,cx+a+w,cy+b+h],fill=(255,255,255,235 if s else 150))
    hero=Image.open('build/lab/hero.png').convert('RGBA'); bg.alpha_composite(hero,((N-hero.width)//2,N-hero.height+3))
    w=t.resize((48,48),0); sh=Image.new('RGBA',(N,N)); a=w.split()[3]; ol=Image.new('RGBA',w.size,(24,16,30,255)); 
    for ox in (-2,-1,0,1,2):
        for oy in (-2,-1,0,1,2): bg.paste(ol,(6+ox,74+oy),a)
    bg.alpha_composite(w,(6,74))
    d=ImageDraw.Draw(bg)
    for x,y,s in ((60,70,3),(66,58,2),(54,60,1),(18,68,2),(70,80,1)):
        d.rectangle([x-s,y,x+s,y],fill='#fff3b0'); d.rectangle([x,y-s,x,y+s],fill='#fff3b0'); d.point((x,y),fill='#ffffff')
    # bevelled frame with cut corners, like a slot
    for i,c in enumerate(('#1d1b22','#1d1b22','#f4ead0','#c9b27c')): d.rectangle([i,i,N-1-i,N-1-i],outline=c)
    for x in range(6):
        for y in range(6-x):
            for q in ((x,y),(N-1-x,y),(x,N-1-y),(N-1-x,N-1-y)): bg.putpixel(q,(0,0,0,0) if x+y<4 else (29,27,34,255))
    bg.resize((512,512),0).save('art/logo.png'); bg.resize((256,256),0).save('art/icon-256.png'); bg.save('res/common/villagewand_icon.png')
