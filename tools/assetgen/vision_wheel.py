"""Art for Vision's HUD. Coordinates are GUI pixels, rendered at two texels per pixel."""
from math import cos, hypot, radians, sin
from pathlib import Path
from PIL import Image, ImageDraw

TEXTURES = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/scarlet/textures"
OUT = TEXTURES / "gui/sprites/vision"
S = 3


class Art:
    def __init__(self, size):
        self.size = size
        self.im = Image.new("RGBA", (size*S, size*S))
        self.d = ImageDraw.Draw(self.im)

    def points(self, coords):
        return [(round(x*S), round(y*S)) for x,y in coords]

    def polygon(self, points, fill):
        self.d.polygon(self.points(points), fill)

    def line(self, points, fill, width=1):
        self.d.line(self.points(points), fill, width=max(1,round(width*S)), joint="curve")

    def arc(self, x, y, radius, start, end, fill, width=1):
        self.d.arc(self.points([(x-radius,y-radius),(x+radius,y+radius)]),start,end,fill,
                   width=max(1,round(width*S)))

    def save(self, name):
        self.im.resize((self.size*2,self.size*2),Image.Resampling.LANCZOS).save(OUT / (name+".png"))


def orbit():
    art = Art(200)
    def polar(r, a):
        a = radians(a)
        return 100+r*sin(a),100-r*cos(a)

    # Only the hub is solid. The six power stations sit along a thin suspended rail.
    for sector in range(6):
        a = sector*60
        art.arc(100,100,73,a-90+15,a-90+45,"#192729",2.1)
        art.arc(100,100,73,a-90+16,a-90+44,"#b4aa8a",.65)
        art.arc(100,100,70,a-90+18,a-90+30,"#647d7f",.7)
        art.arc(100,100,70,a-90+32,a-90+41,"#546b6b",.7)
        for offset in [23,27,30,33,37]:
            art.line([polar(74,a+offset),polar(76 if offset==30 else 75,a+offset)],"#c6b99d",.65)
        art.line([polar(39,a),polar(45,a),polar(48,a-3),polar(53,a-3)],"#77908e",1)
        art.line([polar(39,a+2),polar(44,a+2)],"#c9b18a",.7)
    # Break the rail beneath the upright captions, especially on the two upper diagonals.
    for i in range(6):
        x,y=polar(71,i*60)
        art.d.rectangle(art.points([(x-28,y+15),(x+28,y+25)]),fill=(0,0,0,0))
    for rad,paint in [(38,"#182629"),(36.9,"#9eada5"),(36.1,"#3e5051"),(34.7,"#15282c")]:
        art.polygon([polar(rad,i*22.5+11.25) for i in range(16)],paint)
    art.arc(100,100,32.9,0,360,"#526767",.8)
    for a in (30,150,270):
        art.arc(100,100,37.5,a,a+38,"#decda7",1.15)
    art.save("dial")

    # The broad, filled portion of the highlight belongs to the selected station.
    focus = Art(200)
    focus.arc(100,100,92,257,283,"#ffffff",1.6)
    focus.arc(100,100,89.6,254,265,"#ffffff",.65)
    focus.arc(100,100,89.6,275,286,"#ffffff",.65)
    focus.line([(100,60),(100,55),(103,52),(103,48)],"#ffffff",1.4)
    focus.save("focus")
    active = Art(38)
    active.polygon([(27.2,7.5),(28.8,5.9),(30.4,7.5),(28.8,9.1)],"#ffffff")
    active.save("active")


def stations():
    outer=[(9,2),(29,2),(35,8),(35,24),(26,32),(11,32),(3,24),(3,9)]
    inner=[(10,4),(28,4),(33,9),(33,23),(25,30),(12,30),(5,23),(5,10)]
    for lit in (False,True):
        art=Art(38)
        art.polygon(outer, "#b3aa92" if lit else "#61716e")
        art.polygon(inner, "#313a39" if lit else "#182c30")
        art.polygon([(6,11),(11,5),(27,5),(32,10),(32,13),(6,24)],"#3d5151" if lit else "#263d41")
        art.polygon([(5,22),(14,29),(25,29),(32,23),(32,21),(26,25),(12,25)],"#132327")
        art.line([(4,16),(4,9),(10,3),(20,3)],"#f3e0bd" if lit else "#99a7a1",.8)
        art.line([(33,18),(33,24),(26,30),(21,30)],"#c1a886" if lit else "#617478",1)
        art.line([(12,30),(17,30)],"#e7ca97" if lit else "#78908e",.7)
        art.save("station_lit" if lit else "station")


def icons():
    # Facets share a pearl highlight, a silver-green middle tone and a blue steel shadow.
    hi, mid, low, dark = "#fcf6df","#a1c7c4","#557987","#253f4d"
    a=Art(26)
    a.polygon([(2,18),(6,12),(12,13),(15,17),(10,23),(5,22)],low)
    a.polygon([(3,17),(7,12),(11,13),(8,18)],mid)
    a.polygon([(7,17),(10,13),(14,16),(10,20)],hi)
    a.polygon([(9,16),(12,11),(25,1),(16,13)],mid)
    a.line([(9,17),(15,10),(24,2)],hi,1.4)
    a.line([(15,16),(22,9)],mid,.8)
    a.save("beam")
    a=Art(26)
    a.polygon([(1,23),(8,12),(11,15),(18,5),(20,9),(14,19),(11,18)],low)
    a.polygon([(6,20),(11,11),(15,9),(14,15)],mid)
    a.polygon([(10,15),(14,8),(20,5),(22,9),(18,14),(13,16)],hi)
    a.polygon([(15,10),(18,7),(20,8),(18,11),(15,12)],"#fffdf6")
    a.line([(4,15),(8,9)],mid,1.3)
    a.line([(16,19),(21,14)],mid,1.1)
    a.save("blast")
    a=Art(26)
    a.polygon([(13,2),(23,7),(21,17),(13,24),(5,17),(3,7)],low)
    a.polygon([(13,4),(20,8),(13,12),(6,8)],hi)
    a.polygon([(6,9),(12,13),(12,20),(7,16)],mid)
    a.line([(14,13),(20,9),(18,16),(14,20)],hi,1)
    a.save("guard")
    a=Art(26)
    a.polygon([(9,11),(13,4),(17,11),(13,16)],hi)
    a.polygon([(13,16),(13,9),(17,11)],low)
    for x,y in [(7,13),(3,16)]:
        a.line([(x,y-2),(x-1,y+1),(13,y+5),(27-x,y+1),(26-x,y-2)],mid,1.4)
    a.save("density")
    a=Art(26)
    for y in (4,10,16):
        a.line([(3,y+3),(13,y),(23,y+3),(13,y+6),(3,y+3)],hi if y==4 else mid,1.4)
    for x,y in ((3,7),(13,10),(23,7)):
        a.line([(x,y),(x,y+12)],mid,1.2)
    a.save("stasis")
    a=Art(26)
    a.polygon([(2,20),(13,15),(24,20),(13,25)],low)
    a.polygon([(7,17),(7,11),(11,9),(11,5),(15,3),(19,5),(19,19),(13,22)],mid)
    a.polygon([(15,3),(19,5),(15,7),(11,5)],hi)
    a.polygon([(15,7),(19,5),(19,19),(15,21)],low)
    a.line([(12,7),(12,17)],hi,1.3)
    a.line([(15,3),(15,.8)],hi,1)
    a.save("mindspace")


def portrait(suit, name):
    # Project the suit atlas itself, including its outer skin layer and the finale brow chip.
    skin=Image.open(TEXTURES/"entity/costume/vision"/(suit+".png")).convert("RGBA")
    art=Art(64)
    def tile(rect, overlay=None):
        face=skin.crop(rect)
        if overlay:
            face.alpha_composite(skin.crop(overlay))
        return face
    def plane(tex, origin, across, down, light):
        w,h=tex.size
        def point(u,v):
            return (origin[0]+across[0]*u/w+down[0]*v/h,
                    origin[1]+across[1]*u/w+down[1]*v/h)
        for v in range(h):
            for u in range(w):
                r,g,b,alpha=tex.getpixel((u,v))
                if alpha:
                    color=tuple(min(255,round(c*light)) for c in (r,g,b))+(alpha,)
                    art.polygon([point(u,v),point(u+1,v),point(u+1,v+1),point(u,v+1)],color)
    # Slightly turned shoulders, collar and three visible planes of the block head.
    plane(tile((40,40,56,64),(40,72,56,96)),(14,41),(28,4),(0,29),1)
    plane(tile((88,40,96,64),(88,72,96,96)),(6,41),(9,1),(0,25),.88)
    plane(tile((72,104,80,128),(104,104,112,128)),(42,44),(10,-4),(0,24),.92)
    plane(tile((16,0,32,16),(80,0,96,16)),(15,13),(27,3),(8,-5),1.12)
    plane(tile((32,16,48,32),(96,16,112,32)),(42,16),(8,-5),(0,27),.77)
    plane(tile((16,16,32,32),(80,16,96,32)),(15,13),(27,3),(0,27),1.08)
    # A flat cut at the bust would be visible over the glass. Follow the lower rim.
    for y in range(art.im.height):
        for x in range(art.im.width):
            if hypot(x/S-32,y/S-30)>28.8:
                art.im.putpixel((x,y),(0,0,0,0))
    art.save(name)


if __name__=="__main__":
    OUT.mkdir(parents=True,exist_ok=True)
    orbit()
    stations()
    icons()
    for suit,name in [("mind_stone_vision_suit","stone"),("white_vision_suit","optic"),
                      ("visionquest_suit","chip"),("synthezoid","synthezoid")]:
        portrait(suit,name)
