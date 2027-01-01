"""Draws the section buttons beside the creative tab: textures/gui/creative_section.png, closed at u=0 and open at u=32, 26x19 each."""
from pathlib import Path
from PIL import Image, ImageDraw

GOLD, LIGHT = (214, 148, 40), (255, 214, 110)
im = Image.new('RGBA', (64, 32)); d = ImageDraw.Draw(im)
for u, is_open in ((0, False), (32, True)):
    x = u if is_open else u+3
    d.rectangle((x+1, 0, u+25, 18), fill=(16, 6, 22)); d.rectangle((x, 1, u+25, 17), fill=(16, 6, 22))
    d.rectangle((x+1, 1, u+25, 17), fill=GOLD if is_open else (104, 58, 132))
    d.rectangle((x+2, 2, u+25, 16), fill=(92, 42, 122) if is_open else (52, 24, 72))
    d.line((x+1, 1, u+25, 1), fill=LIGHT if is_open else (134, 82, 164))
im.save(Path(__file__).parent.parent/'src/main/resources/assets/libri/textures/gui/creative_section.png')
