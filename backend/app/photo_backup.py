"""Export and import the file portion of a stopped-writer database backup."""
import argparse
import json
from pathlib import Path
from uuid import UUID

from .db import connect
from .photos import digest, read_photo, store_photo


def export_photos(bundle: Path):
    folder = bundle / "photos"
    folder.mkdir()
    with connect() as db:
        rows = db.execute("SELECT id, sha256 FROM images ORDER BY id").fetchall()
    manifest = {}
    for row in rows:
        image_id = row["id"]
        checksum = row["sha256"]
        (folder / f"{image_id}.blob").write_bytes(read_photo(image_id, checksum))
        manifest[str(image_id)] = checksum
    (bundle / "photos.json").write_text(json.dumps(manifest, indent=2), encoding="utf-8")


def import_photos(bundle: Path):
    manifest = json.loads((bundle / "photos.json").read_text(encoding="utf-8"))
    for key, checksum in manifest.items():
        image_id = UUID(key)
        raw = (bundle / "photos" / f"{image_id}.blob").read_bytes()
        if digest(raw) != checksum:
            raise RuntimeError(f"Контрольная сумма фото {image_id} в копии не совпадает")
        store_photo(image_id, raw, repair=True)


def verify_photos():
    with connect() as db:
        rows = db.execute("SELECT id, sha256 FROM images ORDER BY id").fetchall()
    for row in rows:
        read_photo(row["id"], row["sha256"])
    return len(rows)


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("action", choices=["export", "import", "verify"])
    parser.add_argument("bundle", type=Path, nargs="?", default=Path("/bundle"))
    options = parser.parse_args()
    if options.action == "export":
        export_photos(options.bundle)
    elif options.action == "import":
        import_photos(options.bundle)
    else:
        print(f"Проверено фотографий: {verify_photos()}")
