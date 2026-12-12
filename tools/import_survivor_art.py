#!/usr/bin/env python3
"""Import your own Dead of Winter survivor card photos as in-game portraits.

The app never bundles third-party artwork. If you own the physical game, point this
script at photos of the survivor cards and it writes correctly named, square,
512px JPEGs into the Android resource folder, where the game picks them up
automatically (see docs/dow-survivor-art.md).

Usage
    python3 tools/import_survivor_art.py <photo_dir> [--out DIR] [--size 512]
                                        [--focus center|top]

Photo naming
    <survivor_id>.jpg          e.g. alexis_grey.jpg
    img_dow_survivor_<id>.jpg  e.g. img_dow_survivor_alexis_grey.jpg
    Any of .jpg/.jpeg/.png/.webp.

Each photo is centre-cropped to a square (use --focus top when the face sits high
in the frame) and resized, so phone photos straight from the camera work.
"""
from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path

try:
    from PIL import Image
except ImportError:  # pragma: no cover - environment hint
    print("Pillow is required: python3 -m pip install pillow", file=sys.stderr)
    raise

ROOT = Path(__file__).resolve().parents[1]
SURVIVORS_KT = ROOT / "app/src/main/java/com/example/games/deadofwinter/data/DowSurvivors.kt"
DEFAULT_OUT = ROOT / "app/src/main/res/drawable-nodpi"
VALID_EXT = {".jpg", ".jpeg", ".png", ".webp"}


def known_ids() -> set[str]:
    text = SURVIVORS_KT.read_text(encoding="utf-8")
    return set(re.findall(r'id\s*=\s*"([a-z0-9_]+)"', text))


def parse_id(stem: str) -> str | None:
    name = stem.lower()
    if name.startswith("img_dow_survivor_"):
        return name[len("img_dow_survivor_"):]
    return name


def square_crop(image: Image.Image, focus: str) -> Image.Image:
    width, height = image.size
    edge = min(width, height)
    if focus == "top":
        top = 0
    else:
        top = (height - edge) // 2
    left = (width - edge) // 2
    return image.crop((left, top, left + edge, top + edge))


def main() -> int:
    parser = argparse.ArgumentParser(description="Import survivor card photos as game portraits.")
    parser.add_argument("photo_dir", type=Path)
    parser.add_argument("--out", type=Path, default=DEFAULT_OUT)
    parser.add_argument("--size", type=int, default=512)
    parser.add_argument("--focus", choices=("center", "top"), default="center")
    args = parser.parse_args()

    photos = sorted(p for p in args.photo_dir.iterdir() if p.suffix.lower() in VALID_EXT)
    if not photos:
        print(f"No images found in {args.photo_dir}")
        return 2

    ids = known_ids()
    args.out.mkdir(parents=True, exist_ok=True)

    written, unknown = [], []
    for photo in photos:
        survivor_id = parse_id(photo.stem)
        if survivor_id is None or survivor_id not in ids:
            unknown.append(photo.name)
            continue
        with Image.open(photo) as image:
            image = image.convert("RGB")
            cropped = square_crop(image, args.focus)
            resized = cropped.resize((args.size, args.size), Image.LANCZOS)
            target = args.out / f"img_dow_survivor_{survivor_id}.jpg"
            resized.save(target, "JPEG", quality=90, optimize=True)
            written.append(target.name)

    for name in written:
        print(f"wrote {name}")
    if unknown:
        print("\nSkipped (name did not match a survivor id):")
        for name in unknown:
            print(f"  {name}")

    missing = ids - {n[len('img_dow_survivor_'):-len('.jpg')] for n in written}
    print(f"\n{len(written)} portraits imported, {len(missing)} survivors still use drawn art.")
    if missing:
        preview = ", ".join(sorted(missing)[:8])
        suffix = " …" if len(missing) > 8 else ""
        print(f"Missing: {preview}{suffix}")
    print("Rebuild and install to see them: ./gradlew :app:assembleDebug")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
