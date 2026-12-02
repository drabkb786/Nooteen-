#!/usr/bin/env python3
"""Stage a separately reviewed local TFLite artifact. No download or automatic trust."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import shutil

parser = argparse.ArgumentParser()
parser.add_argument("model", type=Path)
parser.add_argument("--sha256", required=True, help="Independently verified SHA256, not a freshly computed untrusted value")
parser.add_argument("--source", required=True)
parser.add_argument("--license", type=Path, required=True, help="Reviewed redistribution license and attribution text")
parser.add_argument("--review", type=Path, required=True, help="Documented model provenance, class order and evaluation")
args = parser.parse_args()
assert re.fullmatch(r"[0-9a-f]{64}", args.sha256), "Use lowercase SHA-256"
length = args.model.stat().st_size
assert 1024 <= length <= 32 * 1024 * 1024
data = args.model.read_bytes()
assert data[4:8] == b"TFL3", "Not a standard TFLite FlatBuffer"
assert hashlib.sha256(data).hexdigest() == args.sha256, "Model hash mismatch"
assert args.license.read_text().strip() and args.review.read_text().strip()
target = Path(__file__).resolve().parents[1] / "app/src/main/assets/visual"
target.mkdir(parents=True, exist_ok=True)
(target / "reviewed.tflite").write_bytes(data)
(target / "reviewed.json").write_text(json.dumps({
    "contract": "rgb224-f32-softmax5-v1", "sha256": args.sha256, "bytes": length,
    "source": args.source
}, indent=2) + "\n")
shutil.copyfile(args.license, target / "MODEL-LICENSE.txt")
shutil.copyfile(args.review, target / "MODEL-REVIEW.txt")
print("Staged local candidate; runtime validation and independent accuracy review still required.")
