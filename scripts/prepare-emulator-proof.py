#!/usr/bin/env python3
"""Precisely scoped, throwaway-CI-only ABI packaging shim.
The production Gradle file is NOT modified in the repository. x86 sherpa-onnx
runtime exists already, but production packaging copies only ARM64. The
workflow restores the original file after producing a non-distributable APK.
"""
import argparse, os
from pathlib import Path

OLD_IF = 'if (runtime.isDirectory && "arm64-v8a" in abis.get()) {'
OLD_COPY = 'lib.copyTo(File(out, "arm64-v8a/${lib.name}"), overwrite = true)'
NEW_IF = 'if (runtime.isDirectory && "x86_64" in abis.get()) {'
NEW_COPY = 'lib.copyTo(File(out, "x86_64/${lib.name}"), overwrite = true)'

def patch(text):
    if text.count(OLD_IF) != 1 or text.count(OLD_COPY) != 1:
        raise ValueError("Production ABI packaging changed; inspect before using proof shim")
    return text.replace(OLD_IF, NEW_IF).replace(OLD_COPY, NEW_COPY)

def main():
    parser=argparse.ArgumentParser()
    parser.add_argument("gradle",type=Path)
    a=parser.parse_args()
    if os.environ.get("EMOCUT_PROOF_ONLY") != "1":
        raise SystemExit("Refusing to modify Gradle outside explicit disposable emulator-proof mode")
    if any(os.environ.get(k) for k in ("CAPCRAFT_KEYSTORE","CAPCRAFT_KEYSTORE_PASSWORD","CAPCRAFT_KEY_ALIAS","CAPCRAFT_KEY_PASSWORD")):
        raise SystemExit("Never use the stable release signer for emulator proof")
    old=a.gradle.read_text()
    a.gradle.write_text(patch(old))
    print("Proof-only x86 runtime packaging shim applied (two lines); no production modification")
if __name__=="__main__":
    main()
