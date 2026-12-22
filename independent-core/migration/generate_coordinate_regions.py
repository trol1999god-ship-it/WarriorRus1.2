"""Use the published EPSG areas of use to index the app's offline catalogue by country."""
import argparse
import json
from pathlib import Path
import re
import sqlite3
import unicodedata


ALIASES = {
    "Russia": "RU", "USA": "US", "UK": "GB", "UAE": "AE", "Kosovo": "XK",
    "South Korea": "KR", "North Korea": "KP", "Palestine Territory": "PS",
    "East Timor": "TL", "Vietnam": "VN", "Laos": "LA", "Moldova": "MD",
    "Ivory Coast": "CI", "Cape Verde": "CV", "Czech Republic": "CZ",
    "Bolivia": "BO", "Venezuela": "VE", "Tanzania": "TZ",
    "Iran": "IR", "Syria": "SY", "Taiwan": "TW", "Brunei": "BN",
    "Congo DR": "CD", "Swaziland": "SZ", "Macedonia": "MK", "Turkey": "TR",
    "Macau": "MO", "Macao": "MO", "Hong Kong": "HK", "Reunion": "RE",
}


def normalize(text):
    return "".join(char for char in unicodedata.normalize("NFKD", text.casefold())
                   if not unicodedata.combining(char))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--proj-db", type=Path, required=True)
    parser.add_argument("--iso-codes", type=Path, required=True)
    parser.add_argument("--catalog", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    aliases = {}
    for country in json.loads(args.iso_codes.read_text())["3166-1"]:
        for field in ("name", "common_name", "official_name"):
            if field in country:
                aliases[normalize(country[field])] = country["alpha_2"]
    aliases.update((normalize(name), code) for name, code in ALIASES.items())
    aliases.pop("georgia", None)
    countries = re.compile(r"(?<![a-z])(?:"
                           + "|".join(re.escape(name) for name in sorted(aliases, key=len, reverse=True))
                           + r")(?![a-z])")
    codes = {int(row.split("\t", 1)[0]) for row in args.catalog.read_text().splitlines()
             if row and not row.startswith("#")}
    areas = {}
    with sqlite3.connect(args.proj_db.resolve().as_uri() + "?mode=ro", uri=True) as db:
        version, = db.execute("SELECT value FROM metadata WHERE key='EPSG.VERSION'").fetchone()
        if version != "v12.004":
            parser.error("Use the EPSG version of the coordinate catalogue, v12.004")
        for code, name, description in db.execute("""
            SELECT u.object_code, e.name, e.description
            FROM usage AS u JOIN extent AS e
            ON u.extent_auth_name=e.auth_name AND u.extent_code=e.code
            WHERE u.object_auth_name='EPSG'
            AND u.object_table_name IN ('geodetic_crs','projected_crs')
        """):
            if code not in codes:
                continue
            region = areas.setdefault(code, set())
            if name.startswith("World"):
                region.add("*")
                continue
            region.update(aliases[hit.group()] for hit in countries.finditer(normalize(name + "; " + description)))
            if name.startswith("Georgia") and not name.startswith("Georgia - SPCS"):
                region.add("GE")
    rows = ["# EPSG v12.004 | CRS code and ISO 3166-1 area of use"]
    for code, region in sorted(areas.items()):
        if region:
            rows.append(f"{code}\t" + ("*" if "*" in region else ",".join(sorted(region))))
    args.output.write_text("\n".join(rows) + "\n")


if __name__ == "__main__":
    main()
