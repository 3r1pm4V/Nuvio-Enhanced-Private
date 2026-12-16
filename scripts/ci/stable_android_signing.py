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


def certificate_digests(output):
    return re.findall(r"(?m)^CERT_SHA256=([0-9a-f]{64})$", output)


def verifier_jar(signer):
    jar = Path(signer).resolve().parent / "lib" / "apksigner.jar"
    if not jar.is_file():
        fail("Android SDK apksigner library is missing.")
    return str(jar)


def inspect_signature(signer, apk, env):
    source = Path(__file__).resolve().with_name("VerifyApkSigning.java")
    result = subprocess.run(["java", "--class-path", verifier_jar(signer), str(source), str(apk)],
                            env=env, text=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
    return result, certificate_digests(result.stdout)


def signature_matches(result, digests, fingerprint):
    return result.returncode == 0 and digests == [fingerprint]


def report_verification_failure(result, digests, name):
    # Verification receives no signing credentials. Limit output to error diagnostics.
    print(f"Signature check {name}: exit={result.returncode}; public cert digests={digests}", flush=True)
    diagnostic = "\n".join(
        line for line in (result.stderr + "\n" + result.stdout).splitlines()
        if re.search(r"(?i)error|exception|failed|does not verify|unsupported|not found", line)
    )
    if diagnostic:
        print(diagnostic[:4000], flush=True)


def validate_package(aapt, apk, version_code, env):
    badging = subprocess.run([aapt, "dump", "badging", str(apk)], env=env, text=True,
                             stdout=subprocess.PIPE, stderr=subprocess.PIPE)
    package = re.search(r"^package: name='([^']+)' versionCode='(\d+)'", badging.stdout, re.MULTILINE)
    if badging.returncode or not package or package.group(1) != "com.nuviodebug.com" or int(package.group(2)) != version_code:
        actual = (package.group(1), package.group(2)) if package else "unreadable"
        fail(f"APK package ID or versionCode does not match: {apk.name}; actual={actual}; expected=com.nuviodebug.com/{version_code}")


def clean_verification_env(sign_env):
    return {k: v for k, v in sign_env.items() if not k.startswith("NUVIO_ENHANCED_SIGNING_")}


def sign_apk(signer, input_path, output_path, sign_env):
    signed_result = subprocess.run([
        signer, "sign", "--ks", sign_env["NUVIO_ENHANCED_SIGNING_FILE"],
        "--ks-type", sign_env["NUVIO_ENHANCED_SIGNING_STORE_TYPE"],
        "--ks-key-alias", sign_env["NUVIO_ENHANCED_SIGNING_ALIAS"],
        "--ks-pass", "env:NUVIO_ENHANCED_SIGNING_STORE_PASSWORD",
        "--key-pass", "env:NUVIO_ENHANCED_SIGNING_KEY_PASSWORD",
        "--v4-signing-enabled", "false", "--out", str(output_path), str(input_path),
    ], env=sign_env, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
    if signed_result.returncode or not output_path.is_file():
        fail(f"Explicit persistent APK signing failed (exit={signed_result.returncode})")


def run_signing_probe(signer, fingerprint, sign_env, directory):
    """Real SDK signing + certificate verification before building the expensive app."""
    env = clean_verification_env(sign_env)
    sdk = Path(os.environ.get("ANDROID_HOME") or os.environ["ANDROID_SDK_ROOT"])
    platforms = [p for p in (sdk / "platforms").glob("android-*/android.jar")
                 if re.fullmatch(r"android-\d+", p.parent.name)]
    if not platforms:
        fail("Android SDK platform android.jar is missing.")
    platform = max(platforms, key=lambda p: int(p.parent.name.split("-")[1]))
    manifest = Path(directory) / "AndroidManifest.xml"
    unsigned = Path(directory) / "probe-unsigned.apk"
    signed = Path(directory) / "probe-signed.apk"
    manifest.write_text(
        '<manifest xmlns:android="http://schemas.android.com/apk/res/android" '
        'package="com.nuvio.signingprobe" android:versionCode="1" android:versionName="1">'
        '<uses-sdk android:minSdkVersion="24" android:targetSdkVersion="28"/>'
        '<application android:label="Signing probe"/></manifest>', encoding="utf-8")
    linked = subprocess.run([tool_path("aapt2"), "link", "-I", str(platform),
                             "--manifest", str(manifest), "-o", str(unsigned)],
                            env=env, text=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
    if linked.returncode or not unsigned.is_file():
        report_verification_failure(linked, [], "signing probe aapt2 link")
        fail("Could not create signing probe APK.")
    sign_apk(signer, unsigned, signed, sign_env)
    result, digests = inspect_signature(signer, signed, env)
    if not signature_matches(result, digests, fingerprint):
        report_verification_failure(result, digests, "signing probe")
        fail("Real SDK signing probe failed before Gradle build.")
    print("Real SDK signing probe passed with pinned certificate: " + fingerprint, flush=True)


def verify_and_finalize_apks(fingerprint, version_code, sign_env):
    env = clean_verification_env(sign_env)
    output = Path("androidApp/build/outputs/apk/full/debug")
    apks = sorted(output.glob("*.apk"))
    if len(apks) != 4:
        fail("Expected four ABI APKs before signature verification.")
    signer, aapt, zipalign = (tool_path(tool) for tool in ("apksigner", "aapt", "zipalign"))
    for apk in apks:
        validate_package(aapt, apk, version_code, env)
        result, digests = inspect_signature(signer, apk, env)
        if not signature_matches(result, digests, fingerprint):
            report_verification_failure(result, digests, apk.name)
            print("Applying the same pinned persistent certificate explicitly to " + apk.name, flush=True)
            # Work on separate files; never overwrite an APK until final verification passes.
            with tempfile.TemporaryDirectory(prefix=".sign-", dir=output) as directory:
                aligned = Path(directory) / "aligned.apk"
                signed = Path(directory) / "signed.apk"
                aligned_result = subprocess.run(
                    [zipalign, "-f", "-P", "16", "4", str(apk), str(aligned)],
                    env=env, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
                if aligned_result.returncode:
                    fail("APK alignment failed for " + apk.name)
                sign_apk(signer, aligned, signed, sign_env)
                result, digests = inspect_signature(signer, signed, env)
                if not signature_matches(result, digests, fingerprint):
                    report_verification_failure(result, digests, apk.name)
                    fail("Final APK signature verification failed for " + apk.name)
                validate_package(aapt, signed, version_code, env)
                signed.replace(apk)
            # AGP might have generated a v4 sidecar for the original signature.
            apk.with_name(apk.name + ".idsig").unlink(missing_ok=True)
        print(f"Verified {apk.name}: package=com.nuviodebug.com, versionCode={version_code}, cert={fingerprint}", flush=True)

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true")
    parser.add_argument("--version-name")
    parser.add_argument("--compact", action="store_true", help="Enable conservative compact debug/R8 build")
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
        # Detect missing/incompatible SDK signer before the expensive Gradle build.
        signer = tool_path("apksigner")
        for tool in ("aapt", "zipalign"):
            tool_path(tool)
        signer_version = subprocess.run([signer, "version"], env=clean_verification_env(env),
                                        text=True, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
        if signer_version.returncode:
            report_verification_failure(signer_version, [], "apksigner version")
            fail("Android SDK apksigner cannot run.")
        print("Android SDK apksigner version: " + signer_version.stdout.strip(), flush=True)
        print("Android SDK build tools: " + Path(signer).parent.name, flush=True)
        run_signing_probe(signer, fingerprint, env, directory)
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
                                 "--no-configuration-cache", "--no-build-cache", "--stacktrace"] +
                                (["-Pnuvio.android.compactDebug=true"] if args.compact else []), env=env)
        if result.returncode:
            fail("Android build failed.")
        verify_and_finalize_apks(fingerprint, version_code, env)


if __name__ == "__main__":
    main()
