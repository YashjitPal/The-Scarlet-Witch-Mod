"""Paint the unwrapped inner surface of Vision's Mindspace, from the sky down to the ground."""
from math import cos, exp, pi, sin
from pathlib import Path
from random import Random

from PIL import Image, ImageDraw

W, H = 2048, 416
output = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/scarlet/textures/environment/mindspace_wall.png"
rng = Random(3817)
wall = Image.new("RGBA", (W, H))
pixels = wall.load()

for x in range(W):
    angle = 2 * pi * x / W
    bank = .63 + .12*sin(3*angle) + .055*cos(7*angle)
    ridge = bank + .047*sin(13*angle) + .018*cos(27*angle)
    strength = .19 + .81*(.5+.5*cos(5*angle-.6))**2
    for y in range(H):
        v = y / H
        mist = exp(-((v-bank)/.23)**2)
        light = mist * (.52 + .22*sin(5*angle + v*7) + .14*cos(11*angle - v*4))
        # Diffuse blue around the sharp etched tracks, with darker water-clear intervals.
        halo = strength * exp(-((v-ridge)/.065)**2)
        stripe = 4 if y % 4 == 0 else 0
        pixels[x, y] = (int(4+5*light+6*halo), int(23+54*light+67*halo),
                        min(255,int(87+99*light+73*halo+stripe)), int(105+53*v+40*mist+21*halo))

draw = ImageDraw.Draw(wall)


def bar(x, y, width, height, color):
    left = x % W
    draw.rectangle((left, y, left+width-1, y+height-1), fill=color)
    if left+width > W:
        draw.rectangle((0, y, left+width-W-1, y+height-1), fill=color)


for _ in range(245):
    x, y = rng.randrange(W), rng.randrange(-10, H)
    # Separate islands of pixel memory, with a denser column through one side of each island.
    size = rng.randint(9, 46)
    for _ in range(size*2):
        dx, dy = int(rng.gauss(0,size*.43)), int(rng.gauss(0,size*.69))
        bright = rng.random()
        if bright < .09:
            tone = (120,214,250,194)
        elif bright < .36:
            tone = (40,144,215,174)
        elif bright < .72:
            tone = (22,80,148,172)
        else:
            tone = (12,35,72,168)
        bar(x+dx, y+dy, rng.choice((1,1,2,3,5)), rng.choice((1,1,2,3)), tone)
    length = rng.randint(4,size+8)
    bar(x,y,1,length,(47,137,193,166))
    bar(x+1,y+length-1,rng.randint(3,14),1,(69,159,218,167))
    for k in range(rng.randint(2,5)):
        bar(x+3,y+4*k,rng.randint(2,8),1,(71,131,184,145))

# Groups of neighboring filaments share a winding course, then fragment into stepped ends.
for _ in range(350):
    x = rng.randrange(W)
    a = 2*pi*x/W
    y = int(H*(.63+.12*sin(3*a)+.055*cos(7*a)+.047*sin(13*a)+.018*cos(27*a))) + int(rng.gauss(0,14))
    for j in range(rng.randint(2,6)):
        length = rng.randint(2,12)
        bar(x,y-1,length,3,(16,87,189,207))
        bar(x,y,length,1,rng.choice(((34,159,246,236),(51,188,246,234),(103,215,255,240))))
        x += length
        y += rng.choice((-2,-1,0,1,2))

# Broken horizontal runs give the cylinder a readable curve from the tower.
for _ in range(220):
    x, y = rng.randrange(W), rng.randrange(H)
    for j in range(rng.randint(2,6)):
        length = rng.randint(2,18)
        bar(x,y,length,1,rng.choice(((44,107,179,166),(55,158,214,158),(19,63,131,162))))
        x += length + rng.randint(2,8)

output.parent.mkdir(parents=True,exist_ok=True)
wall.save(output,optimize=True)
