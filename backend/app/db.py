import os
from pathlib import Path
import psycopg
from psycopg.rows import dict_row
from .photos import migrate_photos

DATABASE_URL = os.getenv('DATABASE_URL', 'postgresql://recipes:recipes_local_demo@127.0.0.1:55432/recipes')

def connect():
    return psycopg.connect(DATABASE_URL, row_factory=dict_row, connect_timeout=5)

def get_db():
    with connect() as db:
        yield db

def initialize():
    with connect() as db:
        db.execute("SELECT pg_advisory_xact_lock(hashtextextended(current_schema() || ':recipe_schema',0))")
        db.execute(Path(__file__).with_name('schema.sql').read_text(encoding='utf-8'))
        migrate_photos(db)

if __name__ == '__main__':
    initialize()
