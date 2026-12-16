import contextlib
import io
import subprocess
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

import stable_android_signing as signing


class SigningVerificationTest(unittest.TestCase):
    def test_digest_parser_accepts_only_machine_readable_certificate(self):
        fingerprint = "ab" * 32
        text = "CERT_SHA256=" + fingerprint + "\n"
        text += "V2 Signer: certificate SHA-256 digest: " + "cd" * 32 + "\n"
        text += "CERT_SHA256=short\n"
        self.assertEqual(signing.certificate_digests(text), [fingerprint])
        self.assertEqual(signing.certificate_digests("CERT_SHA256=" + fingerprint + "junk"), [])

    def test_requires_success_and_exactly_one_pinned_signer(self):
        pin = "ab" * 32
        for code, digests, expected in [(0, [pin], True), (1, [pin], False),
                                         (0, [pin, pin], False), (0, ["cd" * 32], False)]:
            self.assertEqual(signing.signature_matches(subprocess.CompletedProcess([], code), digests, pin), expected)

    def test_verification_env_contains_no_signing_material(self):
        self.assertEqual(signing.clean_verification_env({
            "NUVIO_ENHANCED_SIGNING_STORE_PASSWORD": "fake",
            "NUVIO_ENHANCED_SIGNING_FILE": "fake",
            "PATH": "/bin"}), {"PATH": "/bin"})

    def test_explicit_signing_only_replaces_after_matching_final_certificate(self):
        pin = "ab" * 32
        for final_pin in (pin, "cd" * 32):
            with self.subTest(final_pin=final_pin), tempfile.TemporaryDirectory() as directory:
                import os
                old = os.getcwd()
                try:
                    os.chdir(directory)
                    output = Path("androidApp/build/outputs/apk/full/debug")
                    output.mkdir(parents=True)
                    for n in range(4):
                        (output / f"apk{n}.apk").write_bytes(b"original")
                    env = {
                        "NUVIO_ENHANCED_SIGNING_FILE": "fake",
                        "NUVIO_ENHANCED_SIGNING_STORE_TYPE": "PKCS12",
                        "NUVIO_ENHANCED_SIGNING_ALIAS": "fixture",
                        "NUVIO_ENHANCED_SIGNING_STORE_PASSWORD": "fake",
                        "NUVIO_ENHANCED_SIGNING_KEY_PASSWORD": "fake",
                    }
                    def fake_run(args, **kwargs):
                        if args[:2] == ["aapt", "dump"]:
                            return subprocess.CompletedProcess(args, 0, "package: name='com.nuviodebug.com' versionCode='1001'\n", "")
                        if args[:2] == ["java", "--class-path"]:
                            self.assertNotIn("NUVIO_ENHANCED_SIGNING_KEY_PASSWORD", kwargs["env"])
                            digest = final_pin if Path(args[-1]).name == "signed.apk" else "ef" * 32
                            return subprocess.CompletedProcess(args, 0, "CERT_SHA256=" + digest, "")
                        if args[0] == "zipalign":
                            Path(args[-1]).write_bytes(b"aligned")
                        elif args[:2] == ["apksigner", "sign"]:
                            self.assertIn("env:NUVIO_ENHANCED_SIGNING_KEY_PASSWORD", args)
                            Path(args[args.index("--out") + 1]).write_bytes(b"signed")
                        else:
                            self.fail(str(args))
                        return subprocess.CompletedProcess(args, 0, b"", b"")

                    with patch.object(signing, "tool_path", side_effect=lambda tool: tool), \
                        patch.object(signing, "verifier_jar", return_value="fake.jar"), \
                        patch.object(signing.subprocess, "run", side_effect=fake_run), contextlib.redirect_stdout(io.StringIO()):
                        if final_pin == pin:
                            signing.verify_and_finalize_apks(pin, 1001, env)
                        else:
                            with self.assertRaises(SystemExit):
                                signing.verify_and_finalize_apks(pin, 1001, env)
                    self.assertEqual((output / "apk0.apk").read_bytes(), b"signed" if final_pin == pin else b"original")
                finally:
                    os.chdir(old)


if __name__ == "__main__":
    unittest.main()
