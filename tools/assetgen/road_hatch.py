"""Pixel texture for the wooden Witches' Road lid."""
from pathlib import Path
import math
import random
from PIL import Image, ImageDraw

output = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/scarlet/textures/entity"
size = 128
points = [(round(64 + 62 * math.sin(i * math.tau / 5)), round(64 - 62 * math.cos(i * math.tau / 5))) for i in range(5)]
mask = Image.new("L", (size, size))
ImageDraw.Draw(mask).polygon(points, fill=255)
rng = random.Random(1066)
image = Image.new("RGBA", (size, size))
draw = ImageDraw.Draw(image)
for y in range(size):
    for x in range(size):
        board = x // 13
        grain = int(3 * math.sin(y / 13 + x * 1.9)) + rng.randrange(-3, 4)
        tone = (board * 11) % 15 + grain - (13 if x % 13 == 0 else 0)
        image.putpixel((x, y), (40 + tone, 46 + tone, 85 + tone, 255))
star = [(64 + (x-64)*0.66, 64 + (y-64)*0.66) for x,y in points]
draw.line([star[i] for i in (0,2,4,1,3,0)], fill="#211e32", width=5)
draw.line([star[i] for i in (0,2,4,1,3,0)], fill="#af9360", width=2)
draw.ellipse((57,82,70,91), outline="#252435", width=4)
draw.ellipse((57,80,70,89), outline="#d6ad68", width=2)
for x in (40,83):
    draw.rounded_rectangle((x,95,x+5,111),radius=2,fill="#827c75",outline="#282539")
draw.line(points+[points[0]],fill="#292532",width=5)
inset = [(64+(x-64)*0.94,64+(y-64)*0.94) for x,y in points]
draw.line(inset+[inset[0]],fill="#b69a69",width=2)
image.putalpha(mask)
image.save(output / "road_hatch.png")
