import tempfile
import unittest
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
from apk_size_report import analyze, category


class ApkSizeReportTest(unittest.TestCase):
    def test_counts_dex_native_resources_without_extraction(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "test.apk"
            with ZipFile(path, "w", compression=ZIP_DEFLATED) as archive:
                archive.writestr("classes.dex", b"d" * 1024)
                archive.writestr("lib/arm64-v8a/libtest.so", b"n" * 2048)
                archive.writestr("res/layout/main.xml", b"<xml/>")
                archive.writestr("assets/sample", b"a" * 100)
            info = analyze(path)
            self.assertEqual(info["apk_bytes"], path.stat().st_size)
            self.assertEqual(info["groups"]["dex"]["uncompressed"], 1024)
            self.assertEqual(info["groups"]["native"]["uncompressed"], 2048)
            self.assertEqual(info["largest_native_libraries"][0]["path"], "lib/arm64-v8a/libtest.so")
            self.assertEqual(category("assets/classes.dex"), "assets")
            self.assertEqual(category("resources.arsc"), "resources")


if __name__ == "__main__":
    unittest.main()
