#!/usr/bin/env python3
import argparse
import io
import json
import os
from pathlib import PurePosixPath
from pathlib import Path
import sys
import zipfile

try:
    from PIL import Image
except Exception:
    Image = None


def safe_ref(value):
    if not isinstance(value, str):
        return None
    value = value.strip()
    if not value or len(value) > 128:
        return None
    if "/" in value or "\\" in value or ".." in value:
        return None
    allowed = set("ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789._-")
    return value if set(value).issubset(allowed) else None


def collect_refs(snapshot):
    refs = set()
    personal = snapshot.get("personalData", {})
    for item in personal.get("mediaRefs", []):
        if isinstance(item, dict):
            ref = safe_ref(item.get("mediaRef"))
            if ref:
                refs.add(ref)
    for item in personal.get("motorcycles", snapshot.get("motorcycles", [])):
        if isinstance(item, dict):
            ref = safe_ref(item.get("mediaRef"))
            if ref:
                refs.add(ref)
    for item in personal.get("customOilProducts", []):
        if isinstance(item, dict):
            ref = safe_ref(item.get("mediaRef"))
            if ref:
                refs.add(ref)
    for item in personal.get("customTireProducts", []):
        if isinstance(item, dict):
            ref = safe_ref(item.get("mediaRef"))
            if ref:
                refs.add(ref)
    return sorted(refs)


def find_photo(folder, ref):
    exact = folder / ref
    if exact.is_file():
        return exact
    matches = [p for p in folder.rglob("*") if p.is_file() and p.name == ref]
    if len(matches) == 1:
        return matches[0]
    stem_matches = [p for p in folder.rglob("*") if p.is_file() and p.stem == Path(ref).stem]
    if len(stem_matches) == 1:
        return stem_matches[0]
    return None


def convert_webp(source, output_ref):
    if Image is None:
        if source.suffix.lower() == ".webp":
            return source.read_bytes()
        raise RuntimeError("Pillow is required to convert PNG/JPG/AVIF; install pillow")
    with Image.open(source) as image:
        image = image.convert("RGB")
        image.thumbnail((512, 512), Image.Resampling.LANCZOS)
        buffer = io.BytesIO()
        image.save(buffer, format="WEBP", quality=82, method=6)
        return buffer.getvalue()


def pack(json_path, photos_folder, output):
    json_path = Path(json_path).resolve()
    photos_folder = Path(photos_folder).resolve()
    output = Path(output).resolve()
    if not json_path.is_file():
        raise FileNotFoundError(f"JSON file not found: {json_path}")
    if not photos_folder.is_dir():
        raise FileNotFoundError(f"Photo folder not found: {photos_folder}")
    if json_path.is_relative_to(photos_folder):
        raise ValueError("JSON must not be inside the photo folder")
    snapshot = json.loads(json_path.read_text(encoding="utf-8"))
    if not isinstance(snapshot, dict):
        raise ValueError("JSON root must be an object")
    refs = collect_refs(snapshot)
    images = {}
    missing = []
    for ref in refs:
        source = find_photo(photos_folder, ref)
        if source is None:
            missing.append(ref)
            continue
        images[ref] = convert_webp(source, ref)
    if missing:
        raise FileNotFoundError("Missing referenced photos: " + ", ".join(missing))
    snapshot["schemaVersion"] = 8
    output.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(output, "w", compression=zipfile.ZIP_DEFLATED) as bundle:
        bundle.writestr("backup.json", json.dumps(snapshot, ensure_ascii=False, separators=(",", ":")))
        for ref in sorted(images):
            bundle.writestr(str(PurePosixPath("images") / ref), images[ref])
    return len(refs), len(images)


def main():
    parser = argparse.ArgumentParser(description="Pack JSON v7 and local photos into backup_v8.zip")
    parser.add_argument("--json", required=True, help="Source JSON v7 file")
    parser.add_argument("--photos", required=True, help="Local photo folder")
    parser.add_argument("--output", required=True, help="Output ZIP path")
    args = parser.parse_args()
    try:
        refs, images = pack(args.json, args.photos, args.output)
        print(f"Created {args.output} ({refs} references, {images} images)")
        return 0
    except Exception as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
