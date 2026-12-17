#!/usr/bin/env python3
"""Batch-generate the 16 Wingspan design assets with Black Forest Labs FLUX 3.1 via OpenRouter.

All 16 requests are submitted together (one batch, concurrent) and saved directly into
app/src/main/res/drawable-nodpi. Enforces the $0.50 total quota before spending anything.
"""
import base64
import concurrent.futures
import json
import os
import re
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUT_DIR = ROOT / "app/src/main/res/drawable-nodpi"
ENV_PATH = Path("/data/engima/.env")
ENDPOINT = "https://openrouter.ai/api/v1/images/generations"
MODEL = "black-forest-labs/flux-3-1-image"
MAX_BUDGET_USD = 0.50

# per-image USD pricing (high quality)
PRICE_HIGH = {"1K": 0.015, "1.5K": 0.021, "2K": 0.030, "2.5K": 0.065, "3.5K": 0.1015, "4K": 0.14}
PRICE_LOW = {"1K": 0.0075, "1.5K": 0.012, "2K": 0.02, "2.5K": 0.033}

STYLE = (
    "Hand-painted gouache and watercolor illustration in an ornate Art Nouveau naturalist "
    "field-guide aesthetic, warm cream parchment tones, deep forest emerald, muted teal, "
    "burnished gold accents, soft dawn mist, luminous painterly brushwork, rich texture, "
    "elegant and cohesive tabletop board-game art. No text, no letters, no words, no numbers, "
    "no watermark, no signature, no logo."
)

ASSETS = [
    {
        "name": "img_wingspan_hero",
        "resolution": "2K",
        "quality": "high",
        "aspect_ratio": "16:9",
        "prompt": (
            "Panoramic dreamlike dawn landscape where three habitats meet: a deep emerald forest "
            "on the left, a golden wildflower meadow in the center, and a misty teal wetland pond "
            "with reeds on the right. A graceful flock of diverse birds rises across a glowing "
            "amber-and-rose sky, a beautifully carved wooden birdfeeder stands in the meadow, "
            "distant mountains wrapped in fog. " + STYLE
        ),
    },
    {
        "name": "img_wingspan_icon",
        "resolution": "1K",
        "quality": "high",
        "aspect_ratio": "1:1",
        "prompt": (
            "A circular emblem for a birdwatching tabletop game: a swallow with spread wings "
            "curving protectively around a single speckled blue-green egg, framed by an elegant "
            "Art Nouveau ring of laurel leaves, feathers and burnished gold filigree, centered on "
            "deep emerald green. " + STYLE
        ),
    },
    {
        "name": "img_wingspan_board",
        "resolution": "2K",
        "quality": "high",
        "aspect_ratio": "16:9",
        "prompt": (
            "Wide panoramic illustrated game-board landscape seen from a gentle elevated view: "
            "lush forest edge on the left, rolling flower meadow in the middle, calm marsh and "
            "river with water lilies on the right, soft path winding between habitats, delicate "
            "birds perched and flying, wide open luminous center area of misty sky and meadow "
            "that is calm and uncluttered for placing game pieces, subtle decorative corners. " + STYLE
        ),
    },
    {
        "name": "img_wingspan_card_back",
        "resolution": "1K",
        "quality": "high",
        "aspect_ratio": "3:4",
        "prompt": (
            "Ornate vertical card back design, perfectly symmetrical: interlaced feathers, "
            "speckled eggs, oak and laurel leaves, tiny stars and paisley botanical scrollwork, "
            "burnished gold linework on deep forest green and midnight teal, a central oval "
            "medallion with a small bird silhouette, luxurious embossed paper texture, no text. " + STYLE
        ),
    },
    {
        "name": "img_wingspan_mat_parchment",
        "resolution": "1K",
        "quality": "high",
        "aspect_ratio": "16:9",
        "prompt": (
            "Aged warm cream parchment paper background with very subtle watercolor washes of "
            "sage green and pale gold, faint botanical sketches of reeds, feathers, leaves and "
            "eggs in the margins, delicate deckled fibers and soft stains, mostly empty luminous "
            "center, top-down flat lay, no text. " + STYLE
        ),
    },
    {
        "name": "img_wingspan_egg",
        "resolution": "1K",
        "quality": "high",
        "aspect_ratio": "1:1",
        "prompt": (
            "A single precious speckled robin's egg in soft turquoise-blue with tiny brown "
            "freckles, centered on a warm cream parchment background, gentle watercolor shading, "
            "soft drop shadow, glowing rim light, museum specimen illustration. " + STYLE
        ),
    },
    {
        "name": "img_wingspan_birdfeeder",
        "resolution": "1K",
        "quality": "high",
        "aspect_ratio": "1:1",
        "prompt": (
            "A charming carved wooden birdfeeder dice tower shaped like a little cottage, filled "
            "with five colorful wooden food dice showing tiny fish, berry, seed and worm pictograms "
            "(no letters or numbers), seeds and berries scattered around, centered on warm cream "
            "parchment, cozy storybook watercolor still life. " + STYLE
        ),
    },
    {
        "name": "img_wingspan_bonus_art",
        "resolution": "1K",
        "quality": "high",
        "aspect_ratio": "16:9",
        "prompt": (
            "An ornithologist's wooden desk at dawn: an open leather field journal with delicate "
            "pressed feathers and botanical sketches, brass binoculars, a magnifying glass, wax "
            "seals, a folded map, small jars of seeds and berries, warm window light and drifting "
            "dust motes. No legible text. " + STYLE
        ),
    },
    {
        "name": "img_wingspan_exp_european",
        "resolution": "1K",
        "quality": "high",
        "aspect_ratio": "16:9",
        "prompt": (
            "European storybook landscape in golden autumn: a half-timbered village beside an "
            "old beech and birch forest, stone church spire in the distance, white storks, barn "
            "swallows and a tawny owl among the branches, misty rolling hills, warm russet and "
            "sage palette. " + STYLE
        ),
    },
    {
        "name": "img_wingspan_exp_oceania",
        "resolution": "1K",
        "quality": "high",
        "aspect_ratio": "16:9",
        "prompt": (
            "Oceania coastal wilderness at sunset: eucalyptus and tree-fern forest beside a "
            "turquoise lagoon and coral shore, a kookaburra on a branch, colourful parrots and "
            "a shy kiwi near the ferns, distant volcanic headland, peach and teal sky. " + STYLE
        ),
    },
    {
        "name": "img_wingspan_exp_asia",
        "resolution": "1K",
        "quality": "high",
        "aspect_ratio": "16:9",
        "prompt": (
            "Serene Asian landscape at dawn: terraced rice fields and a misty bamboo grove, a "
            "distant tiered pagoda silhouette on a hill, red-crowned cranes in flight and a "
            "vivid kingfisher on a lotus stem, soft fog and cherry blossom petals drifting, "
            "jade green and pale gold palette. " + STYLE
        ),
    },
    {
        "name": "img_wingspan_exp_americas",
        "resolution": "1K",
        "quality": "high",
        "aspect_ratio": "16:9",
        "prompt": (
            "Lush Americas wilderness: emerald Amazon rainforest canopy meeting cloud-forested "
            "Andean peaks with a distant waterfall, jewel-like hummingbirds hovering near "
            "heliconia flowers, a toucan and scarlet macaw, river winding below, sunbeams "
            "through mist. " + STYLE
        ),
    },
    {
        "name": "img_wingspan_round_goal",
        "resolution": "1K",
        "quality": "high",
        "aspect_ratio": "1:1",
        "prompt": (
            "An ornate vintage medal medallion: a woven twig bird's nest holding three glowing "
            "speckled eggs, encircled by laurel branches, tiny feathers and a silk ribbon, "
            "burnished gold and aged bronze relief on deep forest green, centered, no text. " + STYLE
        ),
    },
    {
        "name": "img_wingspan_habitat_forest",
        "resolution": "1K",
        "quality": "high",
        "aspect_ratio": "3:4",
        "prompt": (
            "Vertical illustration of a towering ancient forest at dawn: layered emerald canopy, "
            "mossy trunks, ferns and mushrooms, shafts of golden sunlight, a small songbird "
            "perched on a branch in the foreground, deep green and amber palette. " + STYLE
        ),
    },
    {
        "name": "img_wingspan_habitat_grassland",
        "resolution": "1K",
        "quality": "high",
        "aspect_ratio": "3:4",
        "prompt": (
            "Vertical illustration of a sun-drenched golden grassland: swaying wildflowers, "
            "poppies and seed heads, rolling meadow hills, a lark soaring above, soft clouds in "
            "a warm amber and rose sky, honey-gold and sage palette. " + STYLE
        ),
    },
    {
        "name": "img_wingspan_habitat_wetland",
        "resolution": "1K",
        "quality": "high",
        "aspect_ratio": "3:4",
        "prompt": (
            "Vertical illustration of a tranquil misty wetland at dusk: tall reeds, water lilies, "
            "mirror-still teal pond reflecting a pale moon, a heron standing in the shallows, "
            "dragonflies, distant willow trees, muted teal jade and silver palette. " + STYLE
        ),
    },
]


def load_key() -> str:
    if not ENV_PATH.exists():
        raise SystemExit("Missing /data/engima/.env")
    m = re.search(r"^OPENROUTER_API_KEY=(.+)$", ENV_PATH.read_text(), re.M)
    if not m:
        raise SystemExit("OPENROUTER_API_KEY not found in /data/engima/.env")
    return m.group(1).strip()


def estimate(assets):
    total = 0.0
    for a in assets:
        table = PRICE_HIGH if a["quality"] == "high" else PRICE_LOW
        total += table[a["resolution"]]
    return total


def generate_one(key: str, asset: dict, attempt: int = 0) -> tuple[str, bool, str]:
    body = {
        "model": MODEL,
        "prompt": asset["prompt"],
        "resolution": asset["resolution"],
        "quality": asset["quality"],
        "aspect_ratio": asset["aspect_ratio"],
        "output_format": "jpeg",
        "n": 1,
    }
    data = json.dumps(body).encode()
    req = urllib.request.Request(
        ENDPOINT,
        data=data,
        headers={
            "Authorization": f"Bearer {key}",
            "Content-Type": "application/json",
            "X-Title": "GuildHall Wingspan Assets",
        },
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=240) as resp:
            payload = json.loads(resp.read().decode())
    except urllib.error.HTTPError as e:
        return asset["name"], False, f"HTTP {e.code}: {e.read().decode('utf-8', 'ignore')[:400]}"
    except Exception as e:
        return asset["name"], False, f"error: {e}"

    # OpenRouter image responses are usually {"data":[{"b64_json": "..."}]} or {"data":[{"url": "..."}]}
    item = None
    if isinstance(payload, dict):
        if isinstance(payload.get("data"), list) and payload["data"]:
            item = payload["data"][0]
        elif isinstance(payload.get("images"), list) and payload["images"]:
            item = payload["images"][0]
    raw = None
    if isinstance(item, dict):
        raw = item.get("b64_json") or item.get("image_base64") or item.get("url")
        if raw is None and isinstance(item.get("image_url"), dict):
            raw = item["image_url"].get("url")
    if raw is None and isinstance(payload, dict):
        raw = payload.get("b64_json") or payload.get("url")
    if not raw:
        return asset["name"], False, f"unexpected response: {json.dumps(payload)[:400]}"

    out_path = OUT_DIR / f"{asset['name']}.jpg"
    try:
        if str(raw).startswith("data:"):
            raw = str(raw).split(",", 1)[1]
        if str(raw).startswith("http"):
            img_req = urllib.request.Request(raw, headers={"User-Agent": "GuildHallWingspan/1.0"})
            blob = urllib.request.urlopen(img_req, timeout=120).read()
        else:
            blob = base64.b64decode(raw)
        if len(blob) < 2000:
            return asset["name"], False, f"image too small ({len(blob)} bytes)"
        out_path.write_bytes(blob)
        return asset["name"], True, f"{len(blob) // 1024} KB"
    except Exception as e:
        return asset["name"], False, f"save error: {e}"


def main() -> int:
    selected = ASSETS
    if len(sys.argv) > 1:
        wanted = set(sys.argv[1:])
        selected = [a for a in ASSETS if a["name"] in wanted]
    cost = estimate(selected)
    print(f"Batch size: {len(selected)} images | estimated cost: ${cost:.3f} | quota: ${MAX_BUDGET_USD:.2f}")
    if cost > MAX_BUDGET_USD:
        print("ABORT: batch exceeds quota.")
        return 2
    if not selected:
        print("ABORT: no assets selected.")
        return 2
    key = load_key()
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    start = time.time()
    results = []
    with concurrent.futures.ThreadPoolExecutor(max_workers=len(selected)) as pool:
        futures = [pool.submit(generate_one, key, a) for a in selected]
        for fut in concurrent.futures.as_completed(futures):
            name, ok, msg = fut.result()
            results.append((name, ok, msg))
            print(f"[{'OK' if ok else 'FAIL'}] {name}: {msg}", flush=True)
    ok_count = sum(1 for _, ok, _ in results if ok)
    print(f"Done: {ok_count}/{len(selected)} generated in {time.time() - start:.1f}s | spent ~${cost:.3f}")
    return 0 if ok_count == len(selected) else 1


if __name__ == "__main__":
    raise SystemExit(main())
