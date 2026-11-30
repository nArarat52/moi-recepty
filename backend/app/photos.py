import hashlib
import os
from pathlib import Path
from tempfile import NamedTemporaryFile
from uuid import UUID


def photo_path(image_id: UUID) -> Path:
    return Path(os.getenv("PHOTO_DIR", "photos")) / (str(image_id) + ".blob")


def digest(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def store_photo(image_id: UUID, data: bytes, *, repair: bool = False) -> str:
    path = photo_path(image_id)
    checksum = digest(data)
    path.parent.mkdir(parents=True, exist_ok=True)
    existing = digest(path.read_bytes()) if path.exists() else None
    if existing is not None and existing != checksum and not repair:
        raise RuntimeError(f"Файл фото {image_id} не совпадает с исходными данными")
    if existing != checksum:
        pending = NamedTemporaryFile(dir=path.parent, delete=False)
        temporary = Path(pending.name)
        try:
            with pending:
                pending.write(data)
                pending.flush()
                os.fsync(pending.fileno())
            os.replace(temporary, path)
        finally:
            temporary.unlink(missing_ok=True)
    if os.name == "posix":
        fd = os.open(path.parent, os.O_RDONLY | os.O_DIRECTORY)
        try:
            os.fsync(fd)
        finally:
            os.close(fd)
    return checksum


def read_photo(image_id: UUID, checksum: str) -> bytes:
    data = photo_path(image_id).read_bytes()
    if digest(data) != checksum:
        raise RuntimeError(f"Контрольная сумма фото {image_id} не совпадает")
    return data


def migrate_photos(db):
    legacy = db.execute("""
        SELECT 1 FROM pg_attribute
        WHERE attrelid = 'images'::regclass AND attname = 'data' AND NOT attisdropped
    """).fetchone()
    if not legacy:
        return
    db.execute("LOCK TABLE images IN ACCESS EXCLUSIVE MODE")
    db.execute("ALTER TABLE images ADD COLUMN IF NOT EXISTS sha256 TEXT")
    with db.cursor(name="legacy_photos") as cursor:
        cursor.execute("SELECT id, data FROM images ORDER BY id")
        for item in cursor:
            checksum = store_photo(item["id"], bytes(item["data"]))
            db.execute("UPDATE images SET sha256=%s WHERE id=%s", (checksum, item["id"]))
    db.execute("ALTER TABLE images ALTER COLUMN sha256 SET NOT NULL")
    db.execute("ALTER TABLE images DROP COLUMN data")
