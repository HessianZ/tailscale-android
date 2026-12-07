#!/usr/bin/env python3
import argparse
from zipfile import ZIP_DEFLATED, ZIP_STORED, ZipFile

parser = argparse.ArgumentParser(description="Replace the ARM64 Go library in the base APK.")
parser.add_argument("base_apk")
parser.add_argument("patched_aar")
parser.add_argument("unsigned_apk")
args = parser.parse_args()

library = "lib/arm64-v8a/libgojni.so"
with ZipFile(args.patched_aar) as aar:
    patched = aar.read("jni/arm64-v8a/libgojni.so")

with ZipFile(args.base_apk) as base:
    base.getinfo(library)
    with ZipFile(args.unsigned_apk, "x") as output:
        for info in base.infolist():
            name = info.filename
            if name.startswith("lib/") and not name.startswith("lib/arm64-v8a/"):
                continue
            if name == "stamp-cert-sha256" or (
                name.startswith("META-INF/")
                and name.rsplit(".", 1)[-1].upper() in ("SF", "RSA", "DSA", "EC", "MF")
            ):
                continue
            data = patched if name == library else base.read(info)
            compression = ZIP_STORED if info.compress_type == ZIP_STORED else ZIP_DEFLATED
            output.writestr(name, data, compress_type=compression)
