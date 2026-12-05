import json
import os
import time
import requests

OUTPUT_PATH = "app/src/main/assets/cans_database.json"
TARGET_COUNT = 10000

SEARCH_TERMS = [
    "Monster Energy", "Red Bull", "Rockstar Energy", "Burn Energy",
    "Hell Energy", "Bang Energy", "Ghost Energy", "Prime Hydration",
    "C4 Energy", "Reign", "Non Stop", "Pit Bull", "Black Energy",
    "Celsius", "Alani Nu", "G Fuel", "energy drink"
]

VIBE_MAP = {
    "monster": ("Type in London", "SadSvit / Post-Punk", "Type in London"),
    "red bull": ("Dynasty", "MIIA", "MIIA Dynasty"),
    "non stop": ("Силуети", "SadSvit & СТРУКТУРА ЩАСТЯ", "SadSvit Силуети"),
    "burn": ("After Dark", "Mr.Kitty", "Mr.Kitty After Dark"),
    "hell": ("Kerosene", "Crystal Castles", "Crystal Castles Kerosene"),
    "prime": ("Memory Reboot", "VØJ & Narvent", "Memory Reboot VOJ"),
    "ghost": ("Lost Soul", "NBSPLV", "NBSPLV Lost Soul"),
}

def detect_rarity(name: str, countries: str) -> str:
    n = name.lower()
    if any(k in n for k in ["java", "import", "limited", "stalker", "s.t.a.l.k.e.r", "nitro", "reserve"]):
        return "SECRET"
    if any(k in n for k in ["pipeline", "mango loco", "monarch", "pacific", "khaotic", "ripper", "assault"]):
        return "MYTHIC"
    if any(k in n for k in ["ultra", "zero", "edition", "summer", "winter", "dragon", "tropical"]):
        return "LEGENDARY"
    if any(k in n for k in ["white", "gold", "pink", "blue", "sugar free", "peach"]):
        return "EPIC"
    if "japan" in countries.lower() or "united states" in countries.lower():
        return "RARE"
    return "COMMON"

def get_vibe(brand: str):
    b = brand.lower()
    for key, val in VIBE_MAP.items():
        if key in b:
            return val
    return ("Night Drive Phonk", "Energy Mix", "Phonk Night Drive")

def fetch_cans():
    os.makedirs(os.path.dirname(OUTPUT_PATH), exist_ok=True)
    seen_codes = set()
    cans = []
    headers = {"User-Agent": "EnergyTopApp/2.0 (Android; contact@energytop.app)"}

    for term in SEARCH_TERMS:
        if len(cans) >= TARGET_COUNT:
            break
        for page in range(1, 20):
            if len(cans) >= TARGET_COUNT:
                break
            url = (
                f"https://world.openfoodfacts.org/cgi/search.pl"
                f"?search_terms={requests.utils.quote(term)}"
                f"&search_simple=1&action=process&json=1"
                f"&page={page}&page_size=100"
                f"&fields=code,product_name,brands,quantity,image_front_url,countries"
            )
            try:
                resp = requests.get(url, headers=headers, timeout=20)
                if resp.status_code != 200:
                    print(f"⚠️ HTTP {resp.status_code} для '{term}' p.{page}")
                    break
                data = resp.json()
                products = data.get("products", [])
                if not products:
                    break

                added_now = 0
                for p in products:
                    code = str(p.get("code", "")).strip()
                    name = str(p.get("product_name", "")).strip()
                    img = str(p.get("image_front_url", "")).strip()
                    if not code or not name or not img or code in seen_codes:
                        continue

                    seen_codes.add(code)
                    brand = str(p.get("brands", term)).split(",")[0].strip() or term
                    qty = str(p.get("quantity", "0.5")).lower()

                    vol = 0.5
                    if "250" in qty or "0.25" in qty:
                        vol = 0.25
                    elif "330" in qty or "355" in qty or "0.33" in qty:
                        vol = 0.33
                    elif "473" in qty or "440" in qty:
                        vol = 0.45

                    caffeine = int(round(vol * 320))
                    rarity = detect_rarity(name, str(p.get("countries", "")))
                    track, artist, sp_query = get_vibe(brand)

                    cans.append({
                        "id": code,
                        "name": name,
                        "brand": brand,
                        "volumeLiters": vol,
                        "caffeineMg": caffeine,
                        "defaultPrice": 55.0 if vol >= 0.45 else 45.0,
                        "imageUrl": img,
                        "rarity": rarity,
                        "vibeTrackTitle": track,
                        "vibeArtist": artist,
                        "spotifySearchQuery": sp_query
                    })
                    added_now += 1

                print(f"[{len(cans)}/{TARGET_COUNT}] +{added_now} шт. ('{term}' стор. {page})")
                if added_now == 0:
                    break
                time.sleep(0.4)
            except Exception as e:
                print(f"❌ Помилка запиту ('{term}' p.{page}): {e}")
                time.sleep(1.5)
                break

    with open(OUTPUT_PATH, "w", encoding="utf-8") as f:
        json.dump(cans, f, ensure_ascii=False)
    print(f"✅ Готово! Збережено {len(cans)} банок у {OUTPUT_PATH}")

if __name__ == "__main__":
    fetch_cans()
