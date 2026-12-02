#!/usr/bin/env python3
"""Inspect release APK metadata, 16 KiB native alignment and bundled domain data.
Requires Android SDK build-tools 35+ and readelf. Not an install/runtime test."""
import argparse
import hashlib
import pathlib
import re
import subprocess
import tempfile
import zipfile

EXPECTED_HASH = "c81e0b9db550941af949246ec15262d946d238b9828f75d35fbd76a52afb2c10"
FORBIDDEN = {"RECORD_AUDIO","CAMERA","READ_CONTACTS","SEND_SMS","SYSTEM_ALERT_WINDOW","QUERY_ALL_PACKAGES","REQUEST_INSTALL_PACKAGES","READ_CALL_LOG","READ_SMS","BIND_ACCESSIBILITY_SERVICE"}
def run(*command):
    return subprocess.check_output(command,text=True,stderr=subprocess.STDOUT)
def audit(apk,tools):
    info=run(str(tools/"aapt"),"dump","badging",str(apk))
    if "sdkVersion:'28'" not in info or "targetSdkVersion:'36'" not in info:
        raise ValueError("SDK metadata mismatch")
    if "application-debuggable" in info:
        raise ValueError("Release APK must not be debuggable")
    permissions=run(str(tools/"aapt"),"dump","permissions",str(apk))
    for permission in FORBIDDEN:
        if re.search(r"android\.permission\."+permission+r"(?:['\s]|$)",permissions):
            raise ValueError("Unexpected permission: "+permission)
    run(str(tools/"zipalign"),"-c","-P","16","4",str(apk))
    with zipfile.ZipFile(apk) as z, tempfile.TemporaryDirectory() as temp:
        data=z.read("assets/network/adult-domains.txt")
        if hashlib.sha256(data).hexdigest()!=EXPECTED_HASH or len(data.splitlines())!=61157:
            raise ValueError("APK domain asset integrity mismatch")
        native=[n for n in z.namelist() if n.startswith("lib/") and n.endswith(".so")]
        if not native:
            raise ValueError("Expected native LiteRT libraries not found")
        for entry in native:
            local=pathlib.Path(temp)/"library.so"
            local.write_bytes(z.read(entry))
            segments=run("readelf","-lW",str(local))
            loads=[line.split() for line in segments.splitlines() if line.strip().startswith("LOAD ")]
            if not loads:
                raise ValueError("No ELF load segments: "+entry)
            # 64-bit Android libraries are required to support 16 KiB page sizes.
            if entry.split("/")[1] in ("arm64-v8a","x86_64") and any(int(line[-1],0)<16384 for line in loads):
                raise ValueError("16 KiB ELF alignment failure: "+entry)
        print(f"{apk.name}: {len(native)} native libraries checked; {apk.stat().st_size} bytes")
    return hashlib.sha256(apk.read_bytes()).hexdigest()
def main():
    p=argparse.ArgumentParser()
    p.add_argument("--build-tools",type=pathlib.Path,required=True)
    p.add_argument("apks",type=pathlib.Path,nargs="+")
    a=p.parse_args()
    for apk in a.apks:
        digest=audit(apk,a.build_tools)
        print(f"{digest}  {apk.name}")
if __name__=="__main__":
    main()
