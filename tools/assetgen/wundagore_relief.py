"""Model the Wundagore stone relief as a height field and light it from the upper left."""
from math import cos, pi, sin
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter


def render():
    w, h = 216, 360
    y, x = np.mgrid[:h, :w]
    z = np.zeros((h, w), dtype=float)
    rng = np.random.default_rng(1847)

    def ridge(mask, height, bevel):
        layers = np.asarray(mask.filter(ImageFilter.GaussianBlur(bevel))) / 255
        return height * layers

    def path(points, width, height, fill=False):
        mask = Image.new("L", (w, h))
        draw = ImageDraw.Draw(mask)
        if fill:
            draw.polygon(points, fill=255)
        else:
            draw.line(points, fill=255, width=width, joint="curve")
        z[:] += ridge(mask, height, max(0.65, width * 0.26))

    def curve(start, segments, width, height):
        pts = [start]
        a = np.array(start)
        for b, c, d in segments:
            b, c, d = np.array(b), np.array(c), np.array(d)
            for t in np.linspace(0, 1, 32):
                p = (1-t)**3*a + 3*(1-t)**2*t*b + 3*(1-t)*t*t*c + t**3*d
                pts.append(tuple(p))
            a = d
        path(pts, width, height)

    def bead(cx, cy, rx, ry, height):
        depth = np.maximum(0, 1 - ((x-cx)/rx)**2 - ((y-cy)/ry)**2)
        z[:] += height * depth**1.3

    def ring(cx, cy, rx, ry, width, height, start=0, end=2*pi):
        path([(cx + rx*cos(a), cy + ry*sin(a)) for a in np.linspace(start, end, 200)], width, height)

    # Layered archivolt, guilloche and the interlocking brass-compass patterns of the stone panel.
    for inset, size in [(3,4), (9,2), (15,4), (20,1)]:
        r = 108-inset
        ring(108, 107, r, r, size, 5, pi, 2*pi)
        for edge in (inset, 215-inset):
            path([(edge,107),(edge,354)],size,5)
    for a in np.linspace(pi, 2*pi, 51):
        bead(108+95*cos(a),107+95*sin(a),1.1,1.5,6)
    for cx, cy, r in [(108,101,65),(64,157,47),(152,157,47),(57,251,31),(159,251,31),
                      (55,312,32),(161,312,32),(108,326,18),(108,67,23)]:
        for rr in (r,r-3,r*.77):
            ring(cx,cy,rr,rr,2,4)
        for k in range(12):
            a=k*pi/6
            bead(cx+(r-5)*cos(a),cy+(r-5)*sin(a),1.6,1.6,5)
        if cy < 200:
            for k in range(6):
                a=k*pi/3
                path([(cx+r*cos(a),cy+r*sin(a)),(cx+r*cos(a+2*pi/3),cy+r*sin(a+2*pi/3))],2,4)
        else:
            for a in np.linspace(0,2*pi,17)[:-1]:
                curve((cx+4*cos(a),cy+4*sin(a)), [((cx+17*cos(a+.5),cy+17*sin(a+.5)),
                       (cx+22*cos(a+.22),cy+22*sin(a+.22)),(cx+(r-5)*cos(a),cy+(r-5)*sin(a)))],1,3)

    # Lower the background carving where the figure occludes it.
    silhouette=Image.new("L",(w,h))
    figure=ImageDraw.Draw(silhouette)
    figure.ellipse((96,70,120,109),fill=255)
    figure.polygon([(95,106),(84,119),(30,165),(34,170),(90,143),(92,154),(80,199),
                    (85,282),(104,293),(112,292),(125,282),(133,203),(122,151),(126,140),
                    (181,169),(188,162),(133,125),(122,112),(115,106)],fill=255)
    z *= 1 - np.asarray(silhouette.filter(ImageFilter.GaussianBlur(1.2)))/255
    # A softly modelled figure in front of the incised stone. Swept hair strands curl around the halo.
    for side in (-1,1):
        def pt(xx, yy):
            return (108+side*xx,yy)
        for k in range(6):
            curve(pt(9,87+k*2), [(pt(28,80+k*7),pt(31,54+k*8),pt(45,55+k*7)),
                                  (pt(65,53+k*8),pt(62,30+k*11),pt(77,44+k*10)),
                                  (pt(85,49+k*11),pt(73,61+k*9),pt(68,55+k*9))],5,8)
        # Forearms angle out and down, articulate fingertips against the open stonework.
        arm=[pt(15,112),pt(21,111),pt(30,123),pt(37,140),pt(53,152),pt(70,160),
             pt(68,165),pt(48,159),pt(29,150),pt(16,137)]
        path(arm,5,20,True)
        curve(pt(20,118),[(pt(29,128),pt(28,146),pt(39,148)),(pt(52,155),pt(61,157),pt(68,161))],4,6)
        bead(*pt(69,163),5.5,4.2,12)
        for k in range(4):
            curve(pt(70-k,163+k*.7),[(pt(76-k,165+k),pt(77-k,170+k),pt(80-k*2,168+k*2))],2,8)
        # Feet below the hem.
        bead(*pt(7,289),4.5,15,15)
        bead(*pt(8,303),5,5,12)
    gown=[(99,106),(92,111),(85,120),(89,139),(94,150),(91,164),(83,183),(81,206),
          (85,228),(88,250),(85,280),(94,292),(108,285),(117,291),(126,277),(122,254),
          (128,225),(133,199),(127,176),(120,156),(119,146),(128,126),(123,116),(115,109)]
    path(gown,5,24,True)
    bead(106,124,18,20,13)
    bead(109,174,18,29,8)
    for k in range(7):
        curve((89+k*2,115+k*2), [((97+k*3,136),(119+k*2,160),(119+k,183)),
              ((121+k*2,218),(88+k*3,254),(89+k*4,281))],3,4.8)
    for k in range(4):
        curve((94+k*4,162), [((80+k*3,192),(95+k*5,225),(102+k*3,251))],2,4)
    bead(108,105,7.5,9,13)
    bead(108,88,11,17,24)
    for side in (-1,1):
        def pt(xx, yy):
            return (108+side*xx,yy)
        curve(pt(1,86),[(pt(4,83),pt(7,83),pt(9,85))],2,5)
        curve(pt(2,88),[(pt(5,86),pt(7,86),pt(8,87))],1,-6)
        bead(*pt(6,91),3,3.8,3)
        curve(pt(0,79),[(pt(5,71),pt(14,73),pt(16,63)),
                          (pt(19,74),pt(11,79),pt(10,87))],3,9)
    bead(108,90,2.2,5,7)
    curve((104,96), [((107,94),(109,96),(112,95))],2,4)
    curve((105,97), [((107,98),(109,98),(111,97))],1,-3)
    z += rng.normal(0,.18,(h,w))
    gy,gx=np.gradient(z)
    normal=np.sqrt(1+gx*gx*.18+gy*gy*.18)
    light=(.65-.32*gx-.62*gy)/normal
    grain=rng.normal(0,2.3,(h,w))+1.6*np.sin(x*.065+y*.038)
    value=np.clip(56+light*34+np.clip(z,0,65)*.89+grain,21,190)
    rgb=np.stack((value*1.035,value*1.005,value*.955),axis=-1).astype('uint8')
    output=Path(__file__).resolve().parents[2]/'common/src/main/resources/assets/scarlet/textures/painting/wundagore_relief.png'
    output.parent.mkdir(parents=True,exist_ok=True)
    Image.fromarray(rgb).save(output)


if __name__ == '__main__':
    render()
