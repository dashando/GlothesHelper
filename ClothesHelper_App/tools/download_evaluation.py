import argparse
import json
from collections import Counter
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

import requests

CATEGORY_TYPES = {
    "TOP": {"Shirts", "Tshirts", "Tops", "Sweaters", "Sweatshirts"},
    "BOTTOM": {"Jeans", "Trousers", "Shorts", "Skirts", "Track Pants"},
    "DRESS": {"Dresses"},
    "OUTERWEAR": {"Jackets", "Rain Jacket", "Coats"},
    "SHOES": {"Casual Shoes", "Formal Shoes", "Sports Shoes", "Sandals", "Flats", "Heels", "Sports Sandals", "Flip Flops"},
    "ACCESSORY": {"Handbags", "Belts", "Caps", "Scarves", "Mufflers", "Hats"},
}
COLORS = {"Black": "BLACK", "White": "WHITE", "Grey": "GRAY", "Beige": "BEIGE", "Brown": "BROWN", "Blue": "BLUE", "Navy Blue": "BLUE", "Green": "GREEN", "Red": "RED", "Yellow": "YELLOW", "Purple": "PURPLE", "Pink": "PINK"}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--output", type=Path, default=Path("build/evaluation"))
    parser.add_argument("--offset", type=int, default=0)
    parser.add_argument("--per-category", type=int, default=10)
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    selected = []
    counts = Counter()
    offset = args.offset
    while len(selected) < args.per_category * len(CATEGORY_TYPES) and offset < args.offset + 20000:
        response = requests.get("https://datasets-server.huggingface.co/rows", params={"dataset": "ashraq/fashion-product-images-small", "config": "default", "split": "train", "offset": offset, "length": 100}, timeout=40)
        response.raise_for_status()
        rows = response.json()["rows"]
        if not rows:
            break
        for entry in rows:
            row = entry["row"]
            category = next((name for name, types in CATEGORY_TYPES.items() if row["articleType"] in types), None)
            color = COLORS.get(row["baseColour"])
            if category and color and counts[category] < args.per_category:
                selected.append((entry["row_idx"], row, category, color))
                counts[category] += 1
        offset += 100
        if offset % 1000 == 0:
            print(json.dumps(dict(counts)), flush=True)
    if len(selected) != args.per_category * len(CATEGORY_TYPES):
        raise RuntimeError(f"Not enough labeled examples: {dict(counts)}")

    def download(entry):
        row_index, row, category, color = entry
        destination = args.output / f"{row['id']}.jpg"
        response = requests.get(row["image"]["src"], timeout=40)
        response.raise_for_status()
        destination.write_bytes(response.content)
        return {"file": destination.name, "category": category, "color": color, "source_id": row["id"], "row_index": row_index, "article_type": row["articleType"], "base_colour": row["baseColour"]}

    with ThreadPoolExecutor(max_workers=4) as executor:
        labels = list(executor.map(download, selected))
    (args.output / "labels.json").write_text(json.dumps(labels, indent=2))
    (args.output / "source.json").write_text(json.dumps({"source": "https://www.kaggle.com/datasets/paramaggarwal/fashion-product-images-small", "mirror": "https://huggingface.co/datasets/ashraq/fashion-product-images-small", "selection": "First 10 eligible examples per category from fixed offset, without using model predictions", "offset": args.offset, "next_offset": offset, "count": len(labels), "palette_mapping": COLORS}, indent=2))
    print(json.dumps({"count": len(labels), "counts": dict(counts), "output": str(args.output)}))


if __name__ == "__main__":
    main()
