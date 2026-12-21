"""Run after :app:assembleRelease. Uses synthetic rows, never the phone's database."""
import re
import sqlite3
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
source = (ROOT / "app/src/main/java/com/dosayim/app/data/database/AppDatabase.kt").read_text("utf8")
generated = (ROOT / "app/build/generated/ksp/release/java/com/dosayim/app/data/database/AppDatabase_Impl.java").read_text("utf8")
migration = re.search(r'db.execSQL\("(ALTER TABLE [^"]+)"\)', source)[1]
assert "fallbackToDestructiveMigration" not in source
assert '"dosayim_database"' in source and "Migration(10, 11)" in source
before = sqlite3.connect(":memory:")
before.executescript((ROOT / "scripts/schema-v10.sql").read_text("utf8"))
expected = sqlite3.connect(":memory:")
for sql in re.findall(r'db.execSQL\("(CREATE TABLE IF NOT EXISTS [^"]+)"\)', generated):
    expected.execute(sql)

tables = [row[0] for row in before.execute(
    "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'")]
assert len(tables) == 8
saved = {}
for table in tables:
    cols = before.execute(f"PRAGMA table_info({table})").fetchall()
    for i in range(1, 101):
        values = [i if col[2] in ("INTEGER", "REAL") else f"İş-{i}/fotoğraf-{col[1]}.jpg" for col in cols]
        before.execute(f"INSERT INTO {table} VALUES ({','.join('?' for _ in cols)})", values)
    saved[table] = before.execute(f"SELECT * FROM {table} ORDER BY rowid").fetchall()
before.commit()
with before:
    before.execute(migration)
    before.execute("PRAGMA user_version = 11")
assert before.execute("PRAGMA integrity_check").fetchone() == ("ok",)
for table in tables:
    schema = f"PRAGMA table_info({table})"
    assert before.execute(schema).fetchall() == expected.execute(schema).fetchall(), table
    rows = before.execute(f"SELECT * FROM {table} ORDER BY rowid").fetchall()
    extra = ("",) if table == "musteri_verileri" else ()
    assert rows == [row + extra for row in saved[table]], table
print("v10 -> v11: 800 synthetic rows preserved across 8 tables, schemas match generated Room SQL")
