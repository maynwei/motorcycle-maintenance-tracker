import tempfile
import unittest
import zipfile
from pathlib import Path
import sys
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
import pack_backup_v8


class PackBackupV8Tests(unittest.TestCase):
    def test_pack_synthetic_json_and_png(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            photos = root / "photos"
            photos.mkdir()
            photo = photos / "motorcycle_test.webp"
            Image.new("RGB", (64, 64), (220, 220, 220)).save(photo, "WEBP")
            source = root / "backup-v7.json"
            source.write_text(
                '{"schemaVersion":7,"motorcycles":[{"id":1,"mediaRef":"motorcycle_test.webp"}]}',
                encoding="utf-8",
            )
            output = root / "backup-v8.zip"
            refs, images = pack_backup_v8.pack(source, photos, output)
            self.assertEqual(refs, 1)
            self.assertEqual(images, 1)
            with zipfile.ZipFile(output) as bundle:
                self.assertIn("backup.json", bundle.namelist())
                self.assertIn("images/motorcycle_test.webp", bundle.namelist())
                backup = __import__("json").loads(bundle.read("backup.json"))
                self.assertEqual(backup["schemaVersion"], 8)

    def test_missing_photo_is_clear(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            photos = root / "photos"
            photos.mkdir()
            source = root / "backup-v7.json"
            source.write_text(
                '{"schemaVersion":7,"motorcycles":[{"id":1,"mediaRef":"missing.webp"}]}',
                encoding="utf-8",
            )
            output = root / "backup-v8.zip"
            with self.assertRaisesRegex(FileNotFoundError, "Missing referenced photos"):
                pack_backup_v8.pack(source, photos, output)

    def test_traversal_ref_is_rejected(self):
        self.assertIsNone(pack_backup_v8.safe_ref("../secret.webp"))
        self.assertIsNone(pack_backup_v8.safe_ref("nested/photo.webp"))


if __name__ == "__main__":
    unittest.main()
