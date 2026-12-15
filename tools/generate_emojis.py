"""Generate an offline bilingual emoji catalog from Unicode CLDR 46.
Names and keywords are CLDR data; example templates are DailyMoji originals.
"""
import json
import pathlib
import urllib.request
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(__file__).resolve().parents[1]
ASSETS = ROOT / "app/src/main/assets"
CLDR = "https://raw.githubusercontent.com/unicode-org/cldr/release-46/"
def download(url):
    with urllib.request.urlopen(url, timeout=90) as response:
        return response.read()

def annotations(lang):
    names, keywords = {}, {}
    for folder in ("annotationsDerived", "annotations"):
        xml = ET.fromstring(download(CLDR + f"common/{folder}/{lang}.xml"))
        for a in xml.iter("annotation"):
            cp = a.attrib["cp"].replace("\ufe0f", "")
            value = (a.text or "").strip()
            if not value or value == "↑↑↑":
                continue
            (names if a.get("type") == "tts" else keywords)[cp] = value
    return names, keywords

def main():
    en, en_kw = annotations("en")
    tr, tr_kw = annotations("tr")
    curated = json.loads((ASSETS / "emojis.json").read_text(encoding="utf-8"))
    curated += json.loads((ASSETS / "curated_examples.json").read_text(encoding="utf-8"))
    by_symbol = {}
    for e in curated:
        by_symbol.setdefault(e["emoji"].replace("\ufe0f", ""), {}).update(e)
    test = download("https://unicode.org/Public/emoji/15.1/emoji-test.txt").decode("utf-8")
    result = []
    seen = set()
    group = 'Other'
    for line in test.splitlines():
        if line.startswith('# group:'):
            group = line.split(':', 1)[1].strip()
        if ";" not in line or line.startswith("#"):
            continue
        codes, rest = line.split(";", 1)
        if rest.split("#")[0].strip() != "fully-qualified":
            continue
        points = [int(x, 16) for x in codes.split()]
        # Avoid multiplying the catalog by skin-tone variants.
        if any(0x1F3FB <= x <= 0x1F3FF for x in points):
            continue
        symbol = "".join(map(chr, points))
        key = symbol.replace("\ufe0f", "")
        if key in seen or key not in tr or key not in en:
            continue
        seen.add(key)
        item = {
            "emoji": symbol, "name": tr[key], "englishName": en[key], "category": group,
            "meaning": "Anahtar sözcükler: " + tr_kw.get(key, tr[key]).replace(" | ", ", "),
            "meaningEn": "Keywords: " + en_kw.get(key, en[key]).replace(" | ", ", "),
            "example": f"Bugünün teması: {tr[key]} {symbol}",
            "exampleEn": f"Today's theme: {en[key]} {symbol}",
            "generated": True
        }
        if key in by_symbol:
            item.update(by_symbol[key])
            item["generated"] = not all(k in by_symbol[key] for k in ("meaningEn", "exampleEn"))
        result.append(item)
    assert len(result) >= 1000, f"Only {len(result)} bilingual entries"
    (ASSETS / "catalog.json").write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding="utf-8")
    (ASSETS / "UNICODE-LICENSE.txt").write_bytes(download(CLDR + "LICENSE"))
    print(f"Generated {len(result)} bilingual emoji entries.")

if __name__ == "__main__":
    main()
