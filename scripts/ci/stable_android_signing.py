#!/usr/bin/env python3
"""CI helper: never create an ephemeral signing key, never upload private material."""
import argparse
import base64
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import tempfile


def fail(message):
    raise SystemExit("::error::" + message)


def load_bundle():
    raw = os.environ.get("NUVIO_ENHANCED_SIGNING_BUNDLE", "")
    if not raw:
        fail("Missing NUVIO_ENHANCED_SIGNING_BUNDLE repository secret. No APK was built.")
    try:
        obj = json.loads(raw)
        ks = base64.b64decode(obj["keystore_b64"], validate=True)
        store_password, key_password, alias = (obj[x] for x in ("store_password", "key_password", "alias"))
        store_type = obj.get("store_type", "PKCS12").upper()
        assert 512 <= len(ks) <= 32768
        assert store_type in ("PKCS12", "JKS")
        assert all(isinstance(x, str) and 1 <= len(x) <= 256 and "\n" not in x and "\r" not in x
                   for x in (store_password, key_password, alias))
        fingerprint = obj["certificate_sha256"].lower().replace(":", "")
        assert re.fullmatch(r"[0-9a-f]{64}", fingerprint)
    except (ValueError, TypeError, KeyError, AttributeError, AssertionError):
        fail("Invalid signing bundle. Use the expected JSON format and valid keystore.")
    for value in (store_password, key_password, obj["keystore_b64"]):
        print("::add-mask::" + value, flush=True)
    pin = os.environ.get("NUVIO_ENHANCED_SIGNING_CERT_SHA256", "").strip().lower().replace(":", "")
    if pin and pin != fingerprint:
        fail("Signing certificate differs from the pinned certificate. Stop to protect app updates.")
    return ks, store_password, key_password, alias, store_type, fingerprint


def tool_path(tool):
    sdk = os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT")
    if not sdk:
        fail("Android SDK location is missing.")
    paths = [p for p in (Path(sdk) / "build-tools").glob("*/" + tool) if p.is_file()]
    if not paths:
        fail("Required Android build tool is missing: " + tool)
    def version(p):
        return tuple(int(s) for s in re.findall(r"\d+", p.parent.name))
    return str(max(paths, key=version))


def verify_apks(fingerprint, version_code, env):
    output = Path("androidApp/build/outputs/apk/full/debug")
    apks = sorted(output.glob("*.apk"))
    if len(apks) != 4:
        fail("Expected four ABI APKs before signature verification.")
    signer, aapt = tool_path("apksigner"), tool_path("aapt")
    for apk in apks:
        result = subprocess.run([signer, "verify", "--print-certs", str(apk)], env=env, text=True,
                                stdout=subprocess.PIPE, stderr=subprocess.PIPE)
        digests = re.findall(r"Signer #\d+ certificate SHA-256 digest:\s*([0-9a-fA-F]{64})", result.stdout)
        if result.returncode or [x.lower() for x in digests] != [fingerprint]:
            fail("APK signature verification failed for " + apk.name)
        badging = subprocess.run([aapt, "dump", "badging", str(apk)], env=env, text=True,
                                 stdout=subprocess.PIPE, stderr=subprocess.PIPE)
        package = re.search(r"^package: name='([^']+)' versionCode='(\d+)'", badging.stdout, re.MULTILINE)
        if badging.returncode or not package or package.group(1) != "com.nuviodebug.com" or int(package.group(2)) != version_code:
            fail("APK package ID or versionCode does not match the upgrade plan: " + apk.name)
        print(f"Verified {apk.name}: package=com.nuviodebug.com, versionCode={version_code}, cert={fingerprint}")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true")
    parser.add_argument("--version-name")
    args = parser.parse_args()
    if not args.check and not args.version_name:
        fail("Missing --version-name.")
    ks, store_password, key_password, alias, store_type, fingerprint = load_bundle()
    os.umask(0o077)
    with tempfile.TemporaryDirectory(prefix="nuvio-signing-", dir=os.environ.get("RUNNER_TEMP")) as directory:
        path = Path(directory) / "enhanced.keystore"
        path.write_bytes(ks)
        env = dict(os.environ)
        env.pop("NUVIO_ENHANCED_SIGNING_BUNDLE", None)
        env.update(NUVIO_ENHANCED_SIGNING_FILE=str(path), NUVIO_ENHANCED_SIGNING_STORE_PASSWORD=store_password,
                   NUVIO_ENHANCED_SIGNING_KEY_PASSWORD=key_password, NUVIO_ENHANCED_SIGNING_ALIAS=alias,
                   NUVIO_ENHANCED_SIGNING_STORE_TYPE=store_type)
        # Export public certificate only; password is not included on command line.
        cert = subprocess.run(["keytool", "-exportcert", "-keystore", str(path), "-storetype", store_type,
                               "-alias", alias, "-storepass:env", "NUVIO_ENHANCED_SIGNING_STORE_PASSWORD"],
                              env=env, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
        if cert.returncode or hashlib.sha256(cert.stdout).hexdigest() != fingerprint:
            fail("Signing bundle certificate mismatch or keystore could not be opened.")
        print("Persistent signing certificate SHA-256: " + fingerprint)
        if args.check:
            return
        try:
            version_code = 1000 + int(os.environ["GITHUB_RUN_NUMBER"])
            assert 1000 < version_code <= 2100000000
        except (ValueError, KeyError, AssertionError):
            fail("Invalid GitHub run number.")
        result = subprocess.run(["./gradlew", ":androidApp:assembleFullDebug",
                                 "-Pnuvio.app.versionName=" + args.version_name,
                                 "-Pnuvio.app.versionCode=" + str(version_code),
                                 "-Pnuvio.android.requireStableDebugSigning=true",
                                 "-Pnuvio.android.splitDebugAbis=true",
                                 "-Pnuvio.android.distribution=full",
                                 "-Pnuvio.ios.distribution=appstore",
                                 "--no-configuration-cache", "--no-build-cache", "--stacktrace"], env=env)
        if result.returncode:
            fail("Android build failed.")
        # No key is needed for verification.
        for key in tuple(env):
            if key.startswith("NUVIO_ENHANCED_SIGNING_"):
                env.pop(key, None)
        verify_apks(fingerprint, version_code, env)


if __name__ == "__main__":
    main()
