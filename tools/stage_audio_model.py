#!/usr/bin/env python3
import argparse, hashlib, json, re, shutil
from pathlib import Path
p=argparse.ArgumentParser()
p.add_argument("model",type=Path)
p.add_argument("--sha256",required=True)
p.add_argument("--source",required=True)
p.add_argument("--license",type=Path,required=True)
p.add_argument("--review",type=Path,required=True)
a=p.parse_args()
if not re.fullmatch(r"[a-f0-9]{64}",a.sha256): raise ValueError("Expected independently verified SHA256")
if not 1024 <= a.model.stat().st_size <= 32*1024*1024: raise ValueError("Model size")
b=a.model.read_bytes()
if b[4:8]!=b"TFL3" or hashlib.sha256(b).hexdigest()!=a.sha256: raise ValueError("Model format or hash")
if not a.license.read_text().strip() or not a.review.read_text().strip(): raise ValueError("Missing review")
out=Path(__file__).resolve().parents[1]/"app/src/main/assets/audio"
out.mkdir(parents=True,exist_ok=True)
(out/"reviewed.tflite").write_bytes(b)
(out/"reviewed.json").write_text(json.dumps({"contract":"pcm16k-f32-16000-softmax2-v1","sha256":a.sha256,"bytes":len(b),"source":a.source},indent=2)+"\n")
shutil.copyfile(a.license,out/"MODEL-LICENSE.txt")
shutil.copyfile(a.review,out/"MODEL-REVIEW.txt")
print("Staged candidate; independent license, contract and accuracy evaluation still required.")
