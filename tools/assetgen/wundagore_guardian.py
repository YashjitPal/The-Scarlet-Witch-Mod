"""Paint the guardian's stone plates, volcanic seams, teeth and recessed eyes at model scale."""
from pathlib import Path
from random import Random
from PIL import Image, ImageDraw

image = Image.new("RGB", (128, 128), (54, 52, 54))
draw = ImageDraw.Draw(image)
rng = Random(1910)


def plate(u, v, width, height, base, facets):
    for y in range(height):
        for x in range(width):
            band = (x // 4 + (y + x // 5) // 3) % 5
            value = base + (band - 2) * 3 + rng.randrange(-4, 5)
            image.putpixel((u+x, v+y), (value+4, value+2, value))
    for _ in range(facets):
        x, y = u+rng.randrange(width-6), v+rng.randrange(height-4)
        run = rng.randrange(2, min(8, u+width-x))
        bend = rng.choice((-1, 1))
        draw.line([(x,y+2),(x+run//2,y+2),(x+run//2+1,y+2+bend),(x+run,y+2+bend)],
                  fill=(base-17,base-18,base-16))
        draw.line([(x,y+1),(x+run//2,y+1)],fill=(base+18,base+16,base+12))


plate(0,0,62,27,71,26)
plate(64,0,44,23,70,18)
plate(0,28,49,21,49,16)
plate(52,26,44,22,87,24)
plate(3,50,30,21,57,10)
plate(33,50,39,23,80,19)
plate(0,74,34,21,62,14)
plate(34,75,30,22,73,16)
plate(67,76,26,11,93,9)
plate(65,88,25,16,86,11)
plate(95,86,16,10,102,6)
plate(0,97,40,16,64,16)
# The skull's forward face is a ten by nine panel between its side wraps.
for side in (-1,1):
    def face(x,y):
        return (78+x if side == 1 else 77-x, 9+y)
    draw.line([face(0,1),face(2,2),face(4,0)],fill=(122,113,99))
    draw.line([face(0,4),face(1,3),face(4,2)],fill=(37,31,31))
    draw.line([face(2,5),face(4,4)],fill=(108,94,80))
    draw.line([face(1,7),face(3,6)],fill=(38,29,29))
# A dark lip and tapering ember line read between the projecting teeth.
draw.rectangle((98,48,116,56),fill=(59,32,32))
draw.rectangle((100,50,105,52),fill=(79,26,22))
draw.line([(100,51),(101,50),(104,50),(105,51)],fill=(208,86,47))
draw.line([(102,51),(104,51)],fill=(251,159,86))
draw.rectangle((103,61,110,65),fill=(190,69,32))
draw.line([(104,62),(105,62)],fill=(255,191,104))
draw.rectangle((109,68,114,73),fill=(174,156,128))
draw.line([(110,69),(110,70)],fill=(217,194,151))

output = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/scarlet/textures/entity/wundagore_guardian.png"
image.save(output)
