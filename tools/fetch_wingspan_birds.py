#!/usr/bin/env python3
"""Fetch real, openly-licensed bird photos from Wikipedia/Wikimedia Commons for Wingspan cards.

Saves 480px thumbnails to app/src/main/res/drawable-nodpi/img_wingspan_bird_<id>.jpg and
generates WingspanBirdArt.kt mapping bird ids to drawable resources.
"""
import concurrent.futures
import json
import re
import sys
import urllib.parse
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUT_DIR = ROOT / "app/src/main/res/drawable-nodpi"
ART_KT = ROOT / "app/src/main/java/com/example/games/wingspan/ui/WingspanBirdArt.kt"
UA = "GuildHallWingspan/1.0 (educational tabletop game asset fetch)"

# id -> Wikipedia article title (real species)
BIRDS = {
    # Base game
    "american_robin": "American robin",
    "blue_jay": "Blue jay",
    "northern_cardinal": "Northern cardinal",
    "black_capped_chickadee": "Black-capped chickadee",
    "american_goldfinch": "American goldfinch",
    "red_winged_blackbird": "Red-winged blackbird",
    "bald_eagle": "Bald eagle",
    "osprey": "Osprey",
    "great_blue_heron": "Great blue heron",
    "mallard": "Mallard",
    "wood_duck": "Wood duck",
    "ruby_throated_hummingbird": "Ruby-throated hummingbird",
    "barn_owl": "Western barn owl",
    "red_tailed_hawk": "Red-tailed hawk",
    "wild_turkey": "Wild turkey",
    "mourning_dove": "Mourning dove",
    "common_raven": "Common raven",
    "tree_swallow": "Tree swallow",
    "song_sparrow": "Song sparrow",
    "belted_kingfisher": "Belted kingfisher",
    "downy_woodpecker": "Downy woodpecker",
    "canada_goose": "Canada goose",
    "american_crow": "American crow",
    "ruby_crowned_kinglet": "Ruby-crowned kinglet",
    # European
    "european_robin": "European robin",
    "common_kingfisher": "Common kingfisher",
    "white_stork": "White stork",
    "barn_swallow": "Barn swallow",
    "eurasian_magpie": "Eurasian magpie",
    "tawny_owl": "Tawny owl",
    "great_spotted_woodpecker": "Great spotted woodpecker",
    "common_cuckoo": "Common cuckoo",
    "european_goldfinch": "European goldfinch",
    "grey_heron": "Grey heron",
    "common_buzzard": "Common buzzard",
    "eurasian_jay": "Eurasian jay",
    # Oceania
    "laughing_kookaburra": "Laughing kookaburra",
    "superb_lyrebird": "Superb lyrebird",
    "southern_cassowary": "Southern cassowary",
    "kea": "Kea",
    "australian_king_parrot": "Australian king parrot",
    "rainbow_lorikeet": "Rainbow lorikeet",
    "new_zealand_pigeon": "New Zealand pigeon",
    "morepork": "Morepork",
    "australasian_gannet": "Australasian gannet",
    "white_faced_heron": "White-faced heron",
    "black_swan": "Black swan",
    "welcome_swallow": "Welcome swallow",
    # Asia
    "red_crowned_crane": "Red-crowned crane",
    "indian_peafowl": "Indian peafowl",
    "great_hornbill": "Great hornbill",
    "mandarin_duck": "Mandarin duck",
    "black_crowned_night_heron": "Black-crowned night heron",
    "common_kestrel": "Common kestrel",
    "azure_winged_magpie": "Azure-winged magpie",
    "japanese_white_eye": "Warbling white-eye",
    "oriental_stork": "Oriental stork",
    "red_junglefowl": "Red junglefowl",
    "black_winged_stilt": "Black-winged stilt",
    "asian_koel": "Asian koel",
    # Americas
    "scarlet_macaw": "Scarlet macaw",
    "toco_toucan": "Toco toucan",
    "andean_condor": "Andean condor",
    "resplendent_quetzal": "Resplendent quetzal",
    "ruby_topaz_hummingbird": "Ruby-topaz hummingbird",
    "blue_and_yellow_macaw": "Blue-and-yellow macaw",
    "american_flamingo": "American flamingo",
    "magnificent_frigatebird": "Magnificent frigatebird",
    "northern_mockingbird": "Northern mockingbird",
    "green_honeycreeper": "Green honeycreeper",
    "harpy_eagle": "Harpy eagle",
    "tui": "Tui (bird)",
}


def fetch_meta(titles):
    meta = {}
    for i in range(0, len(titles), 20):
        chunk = titles[i:i + 20]
        q = urllib.parse.urlencode({
            "action": "query",
            "titles": "|".join(chunk),
            "prop": "pageimages",
            "piprop": "thumbnail|original",
            "pithumbsize": "480",
            "redirects": "1",
            "format": "json",
        })
        req = urllib.request.Request("https://en.wikipedia.org/w/api.php?" + q, headers={"User-Agent": UA})
        data = json.load(urllib.request.urlopen(req, timeout=30))
        pages = data.get("query", {}).get("pages", {})
        normalized = {}
        for r in data.get("query", {}).get("redirects", []):
            normalized[r["to"]] = r["from"]
        for page in pages.values():
            title = page.get("title", "")
            norm = normalized.get(title, title)
            thumb = page.get("thumbnail", {}).get("source")
            if thumb:
                meta[norm] = thumb
                meta[title] = thumb
    return meta


def download(item):
    bid, title = item
    thumb = META.get(title)
    if not thumb:
        # try opensearch fallback
        try:
            q = urllib.parse.urlencode({
                "action": "query", "titles": title, "prop": "pageimages",
                "piprop": "thumbnail", "pithumbsize": "480", "format": "json",
            })
            req = urllib.request.Request("https://en.wikipedia.org/w/api.php?" + q, headers={"User-Agent": UA})
            d = json.load(urllib.request.urlopen(req, timeout=25))
            pages = d.get("query", {}).get("pages", {})
            for p in pages.values():
                thumb = p.get("thumbnail", {}).get("source")
                if thumb:
                    break
        except Exception:
            thumb = None
    if not thumb:
        return bid, False, "no thumbnail"
    try:
        req = urllib.request.Request(thumb, headers={"User-Agent": UA})
        blob = urllib.request.urlopen(req, timeout=40).read()
        if len(blob) < 1500:
            return bid, False, "tiny"
        out = OUT_DIR / f"img_wingspan_bird_{bid}.jpg"
        out.write_bytes(blob)
        return bid, True, f"{len(blob) // 1024}KB"
    except Exception as e:
        return bid, False, str(e)


if __name__ == "__main__":
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    titles = list(dict.fromkeys(BIRDS.values()))
    global META
    META = fetch_meta(titles)
    ok = {}
    with concurrent.futures.ThreadPoolExecutor(max_workers=10) as pool:
        for bid, success, msg in pool.map(download, BIRDS.items()):
            print(("OK  " if success else "MISS"), bid, msg, flush=True)
            if success:
                ok[bid] = f"R.drawable.img_wingspan_bird_{bid}"
    # Generate Kotlin art map
    lines = [
        "package com.example.games.wingspan.ui",
        "",
        "import androidx.annotation.DrawableRes",
        "import com.example.R",
        "",
        "/** Real bird photography fetched from Wikipedia / Wikimedia Commons (see docs/wingspan_assets_credits.md). */",
        "object WingspanBirdArt {",
        "    @DrawableRes",
        "    fun artFor(birdId: String): Int = ART[birdId] ?: 0",
        "",
        "    val ART: Map<String, Int> = mapOf(",
    ]
    for bid in BIRDS:
        if bid in ok:
            lines.append(f'        "{bid}" to R.drawable.img_wingspan_bird_{bid},')
    lines += ["    )", "}", ""]
    ART_KT.parent.mkdir(parents=True, exist_ok=True)
    ART_KT.write_text("\n".join(lines))
    print(f"Downloaded {len(ok)}/{len(BIRDS)} bird images; wrote {ART_KT.name}")
