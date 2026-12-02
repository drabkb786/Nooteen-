#!/usr/bin/env python3
"""Stage a pinned, integrity-checked MIT-licensed adult domain list. Build time only."""
import argparse
import hashlib
import pathlib
import re
import urllib.request

REV = "ebc26a55c012af6ffc6978374de4f633043304c7"
URL = f"https://raw.githubusercontent.com/Sinfonietta/hostfiles/{REV}/pornography-hosts"
RAW_SHA256 = "d017cacf564e80382c5bc659b7998f4bc07c32bfa0d0a1d084f99292529203a4"
NORMAL_SHA256 = "c81e0b9db550941af949246ec15262d946d238b9828f75d35fbd76a52afb2c10"
EXPECTED = 61157
LIMIT = 2 * 1024 * 1024
ROOT = pathlib.Path(__file__).resolve().parents[1]
OUT = ROOT / "app/src/main/assets/network/adult-domains.txt"

def normalize(raw):
    if hashlib.sha256(raw).hexdigest() != RAW_SHA256:
        raise ValueError("Pinned upstream SHA-256 mismatch")
    result = set()
    for line in raw.decode("ascii").splitlines():
        m = re.fullmatch(r"(?:0\.0\.0\.0|127\.0\.0\.1)\s+([A-Za-z0-9.-]+)(?:\s*(?:#.*)?)", line.strip())
        if not m:
            continue
        domain = m.group(1).lower().removesuffix(".")
        labels = domain.split(".")
        if len(domain) > 253 or len(labels) < 2 or labels[-1].isdigit():
            continue
        if not all(len(x) <= 63 and re.fullmatch(r"[a-z0-9](?:[a-z0-9-]*[a-z0-9])?", x) for x in labels):
            continue
        result.add(domain)
    data = ("\n".join(sorted(result)) + "\n").encode("ascii")
    if len(result) != EXPECTED or hashlib.sha256(data).hexdigest() != NORMAL_SHA256:
        raise ValueError("Normalized list count or SHA-256 mismatch")
    return data

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--source-file", type=pathlib.Path, help="Optional offline copy of exact pinned source")
    args = parser.parse_args()
    if args.source_file:
        with args.source_file.open("rb") as stream:
            raw = stream.read(LIMIT+1)
    else:
        with urllib.request.urlopen(URL, timeout=30) as stream:
            raw = stream.read(LIMIT+1)
    if len(raw) > LIMIT:
        raise ValueError("Source too large")
    data = normalize(raw)
    OUT.parent.mkdir(parents=True, exist_ok=True)
    temporary = OUT.with_suffix(".tmp")
    temporary.write_bytes(data)
    temporary.replace(OUT)
    print(f"Verified pinned list: {EXPECTED} domains, {len(data)} bytes")

if __name__ == "__main__":
    main()
