from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont


ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
MIDNIGHT = "#160D33"
MINT = "#2FF7B5"
LAVENDER = "#A78BFA"
WHITE = "#FFFFFF"
MUTED = "#C8C1DE"


def font(size, bold=False):
    candidates = (
        [r"C:\Windows\Fonts\arialbd.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"]
        if bold
        else [r"C:\Windows\Fonts\arial.ttf", "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"]
    )
    for candidate in candidates:
        try:
            return ImageFont.truetype(candidate, size)
        except OSError:
            continue
    return ImageFont.load_default()


def rounded_card(size, radius=30):
    image = Image.new("RGBA", size, (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    draw.rounded_rectangle(
        (2, 2, size[0] - 3, size[1] - 3),
        radius=radius,
        fill=MIDNIGHT,
        outline="#51466D",
        width=2,
    )
    return image


def cover_art(size):
    art = Image.new("RGB", (size, size), "#4A276D")
    pixels = art.load()
    for y in range(size):
        for x in range(size):
            glow = max(0, 1 - (((x - size * 0.72) ** 2 + (y - size * 0.26) ** 2) ** 0.5) / (size * 0.8))
            pixels[x, y] = (
                int(34 + glow * 90),
                int(22 + glow * 35),
                int(67 + glow * 100),
            )
    draw = ImageDraw.Draw(art)
    draw.ellipse((size * 0.15, size * 0.13, size * 0.86, size * 0.84), outline="#9A72D8", width=max(2, size // 48))
    draw.ellipse((size * 0.27, size * 0.25, size * 0.74, size * 0.72), outline="#6B54A5", width=max(2, size // 60))
    center_y = size * 0.52
    heights = [0.16, 0.32, 0.5, 0.7, 0.42, 0.26, 0.48]
    for index, height in enumerate(heights):
        x = size * (0.22 + index * 0.09)
        half = size * height * 0.24
        draw.line((x, center_y - half, x, center_y + half), fill=MINT, width=max(3, size // 24))
    return art


def paste_cover(image, box, radius=22):
    size = int(min(box[2] - box[0], box[3] - box[1]))
    art = cover_art(size)
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, size - 1, size - 1), radius=radius, fill=255)
    image.paste(art, (int(box[0]), int(box[1])), mask)
    ImageDraw.Draw(image).rounded_rectangle(box, radius=radius, outline="#FFFFFF55", width=2)


def icon(draw, center, kind, color=WHITE, scale=1):
    x, y = center
    w = max(2, int(3 * scale))
    if kind == "previous":
        draw.line((x - 11 * scale, y - 10 * scale, x - 11 * scale, y + 10 * scale), fill=color, width=w)
        draw.polygon(((x + 9 * scale, y - 10 * scale), (x - 5 * scale, y), (x + 9 * scale, y + 10 * scale)), fill=color)
    elif kind == "next":
        draw.line((x + 11 * scale, y - 10 * scale, x + 11 * scale, y + 10 * scale), fill=color, width=w)
        draw.polygon(((x - 9 * scale, y - 10 * scale), (x + 5 * scale, y), (x - 9 * scale, y + 10 * scale)), fill=color)
    elif kind == "play":
        draw.polygon(((x - 7 * scale, y - 11 * scale), (x + 11 * scale, y), (x - 7 * scale, y + 11 * scale)), fill=color)
    elif kind == "pause":
        draw.rounded_rectangle((x - 8 * scale, y - 10 * scale, x - 2 * scale, y + 10 * scale), radius=2, fill=color)
        draw.rounded_rectangle((x + 2 * scale, y - 10 * scale, x + 8 * scale, y + 10 * scale), radius=2, fill=color)
    elif kind == "shuffle":
        draw.line((x - 10 * scale, y - 7 * scale, x - 4 * scale, y - 7 * scale, x + 5 * scale, y + 7 * scale, x + 10 * scale, y + 7 * scale), fill=color, width=w)
        draw.line((x - 10 * scale, y + 7 * scale, x - 4 * scale, y + 7 * scale, x + 5 * scale, y - 7 * scale, x + 10 * scale, y - 7 * scale), fill=color, width=w)
        draw.polygon(((x + 7 * scale, y - 11 * scale), (x + 12 * scale, y - 7 * scale), (x + 7 * scale, y - 3 * scale)), fill=color)
        draw.polygon(((x + 7 * scale, y + 3 * scale), (x + 12 * scale, y + 7 * scale), (x + 7 * scale, y + 11 * scale)), fill=color)
    elif kind == "repeat":
        draw.arc((x - 10 * scale, y - 9 * scale, x + 10 * scale, y + 9 * scale), 205, 25, fill=color, width=w)
        draw.arc((x - 10 * scale, y - 9 * scale, x + 10 * scale, y + 9 * scale), 25, 205, fill=color, width=w)
        draw.polygon(((x + 8 * scale, y - 11 * scale), (x + 12 * scale, y - 5 * scale), (x + 4 * scale, y - 5 * scale)), fill=color)
        draw.polygon(((x - 8 * scale, y + 11 * scale), (x - 12 * scale, y + 5 * scale), (x - 4 * scale, y + 5 * scale)), fill=color)
    elif kind == "heart":
        draw.text((x, y - 2 * scale), "♥", anchor="mm", fill=color, font=font(int(24 * scale), True))


def save_bar():
    image = rounded_card((720, 176), radius=36)
    paste_cover(image, (24, 24, 116, 116), radius=18)
    draw = ImageDraw.Draw(image)
    draw.text((140, 52), "Midnight City", fill=WHITE, font=font(31, True))
    draw.text((140, 99), "M83  ·  Hurry Up, We're Dreaming", fill=MUTED, font=font(22))
    icon(draw, (560, 88), "previous", WHITE, 1.15)
    draw.rounded_rectangle((612, 48, 692, 128), radius=40, fill=MINT)
    icon(draw, (652, 88), "pause", MIDNIGHT, 1.15)
    icon(draw, (686, 88), "next", WHITE, 1.15)
    image.save(OUTPUT / "widget_preview_bar.png", optimize=True)


def save_card():
    image = rounded_card((720, 352), radius=38)
    backdrop = cover_art(96).resize((720, 352), Image.Resampling.BICUBIC).filter(ImageFilter.GaussianBlur(24))
    image.paste(backdrop, (0, 0), image.getchannel("A"))
    tint = Image.new("RGBA", image.size, (10, 5, 28, 105))
    image.alpha_composite(tint)
    draw = ImageDraw.Draw(image)
    paste_cover(image, (28, 30, 144, 146), radius=24)
    draw.text((170, 52), "Midnight City", fill=WHITE, font=font(31, True))
    draw.text((170, 99), "M83", fill=MUTED, font=font(23))
    icon(draw, (666, 86), "heart", "#FFB9D2", 1.25)
    draw.rounded_rectangle((36, 216, 684, 225), radius=5, fill="#FFFFFF42")
    draw.rounded_rectangle((36, 216, 413, 225), radius=5, fill=MINT)
    icon(draw, (83, 293), "shuffle", WHITE, 1.0)
    icon(draw, (218, 293), "previous", WHITE, 1.0)
    draw.rounded_rectangle((324, 265, 396, 321), radius=27, fill=MINT)
    icon(draw, (360, 293), "pause", MIDNIGHT, 1.1)
    icon(draw, (502, 293), "next", WHITE, 1.0)
    icon(draw, (637, 293), "repeat", WHITE, 1.0)
    image.save(OUTPUT / "widget_preview_card.png", optimize=True)


def save_square():
    image = rounded_card((480, 480), radius=52)
    backdrop = cover_art(480).filter(ImageFilter.GaussianBlur(12))
    image.paste(backdrop, (0, 0), image.getchannel("A"))
    overlay = Image.new("RGBA", image.size, (8, 4, 25, 0))
    pixels = overlay.load()
    for y in range(480):
        alpha = int(35 + max(0, y - 150) / 330 * 190)
        for x in range(480):
            pixels[x, y] = (8, 4, 25, min(225, alpha))
    image.alpha_composite(overlay)
    draw = ImageDraw.Draw(image)
    draw.text((34, 30), "DAWI", fill=WHITE, font=font(23, True))
    draw.text((34, 302), "Midnight City", fill=WHITE, font=font(29, True))
    draw.text((34, 342), "M83", fill=MUTED, font=font(22))
    centers = ((142, 420), (240, 420), (338, 420))
    for center, kind in zip(centers, ("previous", "pause", "next")):
        if kind == "pause":
            draw.ellipse((center[0] - 36, center[1] - 36, center[0] + 36, center[1] + 36), fill=MINT)
            icon(draw, center, kind, MIDNIGHT, 1.2)
        else:
            icon(draw, center, kind, WHITE, 1.2)
    image.save(OUTPUT / "widget_preview_square.png", optimize=True)


def main():
    OUTPUT.mkdir(parents=True, exist_ok=True)
    save_bar()
    save_card()
    save_square()


if __name__ == "__main__":
    main()
