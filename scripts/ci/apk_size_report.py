#!/usr/bin/env python3
"""Compare signed single-ABI APKs without extracting or altering their contents."""
import argparse
import json
from collections import defaultdict
from pathlib import Path
from zipfile import ZipFile


def category(name):
    if name.startswith("lib/") and name.endswith(".so"):
        return "native"
    if name.startswith("classes") and name.endswith(".dex") and "/" not in name:
        return "dex"
    if name.startswith("assets/"):
        return "assets"
    if name.startswith("res/") or name.startswith("resources."):
        return "resources"
    return "other"


def analyze(path):
    groups = defaultdict(lambda: {"compressed": 0, "uncompressed": 0, "entries": 0})
    libs = []
    with ZipFile(path) as archive:
        for info in archive.infolist():
            if info.is_dir():
                continue
            key = category(info.filename)
            group = groups[key]
            group["compressed"] += info.compress_size
            group["uncompressed"] += info.file_size
            group["entries"] += 1
            if key == "native":
                libs.append({"path": info.filename, "compressed": info.compress_size,
                             "uncompressed": info.file_size})
    return {"file": path.name, "apk_bytes": path.stat().st_size,
            "groups": dict(sorted(groups.items())),
            "largest_native_libraries": sorted(libs, key=lambda x: -x["compressed"])[:15]}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--baseline", type=Path, required=True)
    parser.add_argument("--optimized", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    optimized = analyze(args.optimized)
    base = analyze(args.baseline) if args.baseline.is_file() else None
    report = {"baseline": base, "optimized": optimized}
    if base:
        saved = base["apk_bytes"] - optimized["apk_bytes"]
        report["saved_bytes"] = saved
        report["saved_percent"] = round(100 * saved / base["apk_bytes"], 2)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(report, indent=2))
    if base and report["saved_bytes"] <= 0:
        print("::warning::Compact APK is not smaller than v4.2.4. Inspect report before recommending it.")


if __name__ == "__main__":
    main()
