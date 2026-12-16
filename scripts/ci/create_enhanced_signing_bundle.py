#!/usr/bin/env python3
"""Run locally once, outside CI. Keep both generated files private and backed up."""
import argparse
import base64
import getpass
import hashlib
import json
import os
from pathlib import Path
import secrets
import subprocess

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output-dir", type=Path, default=Path.home() / "nuvio-enhanced-signing-private")
    parser.add_argument("--existing-keystore", type=Path)
    parser.add_argument("--alias", default="nuvio-enhanced")
    parser.add_argument("--store-type", choices=["PKCS12", "JKS"], default="PKCS12")
    args = parser.parse_args()
    os.umask(0o077)
    target = args.output_dir.expanduser().resolve()
    target.mkdir(parents=True, exist_ok=False)
    env = os.environ.copy()
    if args.existing_keystore:
        ks = args.existing_keystore.expanduser().resolve()
        store_pw = getpass.getpass("Existing store password: ")
        key_pw = getpass.getpass("Existing key password (leave empty if same): ") or store_pw
    else:
        ks = target / "nuvio-enhanced.keystore"
        store_pw = secrets.token_hex(24)
        key_pw = store_pw
        env.update(NUVIO_LOCAL_STORE_PASSWORD=store_pw, NUVIO_LOCAL_KEY_PASSWORD=key_pw)
        subprocess.run(["keytool", "-genkeypair", "-keystore", str(ks), "-storetype", args.store_type,
                        "-storepass:env", "NUVIO_LOCAL_STORE_PASSWORD",
                        "-keypass:env", "NUVIO_LOCAL_KEY_PASSWORD", "-alias", args.alias,
                        "-keyalg", "RSA", "-keysize", "3072", "-validity", "12000",
                        "-dname", "CN=Nuvio Enhanced Private Signing"], env=env, check=True)
    env["NUVIO_LOCAL_STORE_PASSWORD"] = store_pw
    cert = subprocess.check_output(["keytool", "-exportcert", "-keystore", str(ks), "-storetype", args.store_type,
                                   "-alias", args.alias, "-storepass:env", "NUVIO_LOCAL_STORE_PASSWORD"], env=env)
    fingerprint = hashlib.sha256(cert).hexdigest()
    bundle = dict(keystore_b64=base64.b64encode(ks.read_bytes()).decode("ascii"), alias=args.alias,
                  store_password=store_pw, key_password=key_pw, store_type=args.store_type,
                  certificate_sha256=fingerprint)
    if len(json.dumps(bundle).encode()) > 48 * 1024:
        raise SystemExit("Bundle exceeds GitHub secret size limit; contact maintainer for separate secrets.")
    file = target / "nuvio-enhanced-signing-bundle.json"
    with file.open("x", encoding="utf-8") as out:
        json.dump(bundle, out, separators=(",", ":"))
    print("Private bundle saved:", file)
    print("Public SHA-256 fingerprint:", fingerprint)
    print("Never commit, post, or share the bundle. Back it up in encrypted storage.")
    print("Paste file CONTENT into GitHub Actions secret NUVIO_ENHANCED_SIGNING_BUNDLE.")
if __name__ == "__main__":
    main()
