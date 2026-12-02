#!/usr/bin/env python3
"""Check resolved Maven runtime coordinates against the public OSV database.
No device/user data is sent. Any advisory or incomplete query blocks the audit.
This is not a full security or license assessment."""
import argparse
import json
import pathlib
import urllib.request

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("inventory", type=pathlib.Path)
    parser.add_argument("report", type=pathlib.Path)
    args = parser.parse_args()
    packages = sorted(set(tuple(line.split("\t")) for line in args.inventory.read_text().splitlines() if line.strip()))
    if not packages or any(len(p) != 2 or not all(p) for p in packages):
        raise ValueError("Invalid/empty runtime inventory")
    report = {"scope": "resolved Maven runtime dependencies; OSV known advisories only",
              "packages": len(packages), "findings": [], "complete": False}
    args.report.parent.mkdir(parents=True, exist_ok=True)
    try:
        for i in range(0, len(packages), 100):
            batch = packages[i:i+100]
            queries = [{"package":{"ecosystem":"Maven","name":name},"version":version} for name,version in batch]
            request = urllib.request.Request("https://api.osv.dev/v1/querybatch",
                        data=json.dumps({"queries":queries}).encode(), headers={"Content-Type":"application/json"})
            with urllib.request.urlopen(request, timeout=60) as response:
                results = json.load(response)["results"]
            if len(results) != len(batch):
                raise ValueError("Incomplete OSV response")
            for (name,version), result in zip(batch,results):
                if result.get("next_page_token"):
                    raise ValueError("Paginated result requires manual review")
                for vulnerability in result.get("vulns", []):
                    report["findings"].append({"package":name,"version":version,"id":vulnerability["id"]})
        report["complete"] = True
    finally:
        args.report.write_text(json.dumps(report,indent=2)+"\n")
    print(f"Checked {report['packages']} runtime modules; {len(report['findings'])} advisories")
    if report["findings"]:
        raise SystemExit("Known advisories require review before release")

if __name__ == "__main__":
    main()
