#!/usr/bin/env python3
"""Writes check.json, the file that announces a version of Cirrus to the app.

  tools/cirrus_check.py 1.4 notes.json Cirrus.apk Cirrus-armeabi-v7a.apk > check.json

notes.json: {"fr": ["..."], "en": ["..."]}, 16 lines of 220 characters at most. Add --major for a major version.
The APKs must be the files of the release v<version>, under the same names. Publish them before this file.
"""
import argparse
import datetime
import hashlib
import json
import os
import re

URL = "https://github.com/orikami-dev/cirrus/releases/download/v{version}/{name}"
ABIS = {"Cirrus.apk": "arm64-v8a", "Cirrus-armeabi-v7a.apk": "armeabi-v7a"}


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("version")
    parser.add_argument("notes")
    parser.add_argument("apks", nargs="+", metavar="apk")
    parser.add_argument("--major", action="store_true")
    parser.add_argument("--date", default=datetime.date.today().isoformat())
    args = parser.parse_args()

    if not re.fullmatch(r"\d+(\.\d+){1,3}", args.version):
        parser.error("version: numbers only, such as 1.4")

    with open(args.notes, encoding="utf-8") as file:
        notes = json.load(file)
    for language in ("fr", "en"):
        lines = notes.get(language, [])
        if not 0 < len(lines) <= 16 or any(len(line) > 220 for line in lines):
            parser.error(f"notes: 1 to 16 lines of 220 characters at most in « {language} »")

    apks = {}
    for path in args.apks:
        name = os.path.basename(path)
        if name not in ABIS:
            parser.error(f"{name}: expected one of {', '.join(ABIS)}")
        with open(path, "rb") as file:
            data = file.read()
        apks[ABIS[name]] = {
            "url": URL.format(version=args.version, name=name),
            "sha256": hashlib.sha256(data).hexdigest(),
            "size": len(data),
        }
    if len(apks) != len(ABIS):
        parser.error("both APKs are needed: " + ", ".join(ABIS))

    check = {"version": args.version, "date": args.date, "major": args.major, "apks": apks, "notes": notes}
    print(json.dumps(check, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
