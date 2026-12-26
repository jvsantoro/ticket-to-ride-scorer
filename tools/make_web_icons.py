# Draws the locomotive app icon (same design as the Android icon) as PNGs for the web app.
import sys
from PIL import Image, ImageDraw

RED, CREAM, BRASS = (122, 31, 31), (251, 245, 230), (233, 196, 106)

def icon(px, out):
    s = px / 108  # the Android icon is drawn on a 108-unit grid
    pad = 8 * s   # zoom in a little: iOS shows the whole square
    k = (px + 2 * pad) / px
    im = Image.new("RGB", (px, px), RED)
    d = ImageDraw.Draw(im)
    def T(x, y):
        return ((x * s - 54 * s) * k + px / 2, (y * s - 54 * s) * k + px / 2 + 2 * s)
    def rect(x, y, w, h, c): d.rectangle([T(x, y), T(x + w, y + h)], fill=c)
    def circ(cx, cy, r, c):
        (x0, y0), (x1, y1) = T(cx - r, cy - r), T(cx + r, cy + r)
        d.ellipse([x0, y0, x1, y1], fill=c)
    rect(32, 26, 12, 5, CREAM); rect(34, 31, 8, 11, CREAM)          # chimney
    rect(28, 42, 32, 20, CREAM); circ(51, 42, 4, CREAM)             # boiler + dome
    rect(58, 31, 22, 31, CREAM); rect(55, 26, 28, 5, CREAM)         # cab + roof
    rect(63, 35, 12, 10, RED)                                       # window
    rect(24, 62, 59, 5, BRASS)                                      # frame
    d.polygon([T(24, 62), T(18, 74), T(26, 74), T(26, 62)], fill=BRASS)  # cowcatcher
    for cx, r in ((36, 7), (54, 7), (72, 6)): circ(cx, 75, r, CREAM)
    rect(36, 74, 36, 2, BRASS)                                      # coupling rod
    for cx in (36, 54, 72): circ(cx, 75, 2, RED)
    im.save(out)

for px in (180, 192, 512):
    icon(px, f"{sys.argv[1]}/icon-{px}.png")
