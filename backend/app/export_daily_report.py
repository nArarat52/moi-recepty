"""Export the previous Moscow calendar day's catalog activity to CSV."""
import argparse
import csv
from pathlib import Path
from tempfile import TemporaryDirectory

from .db import connect


def export(directory: Path) -> Path:
    with connect() as db:
        activity = db.execute("""
            SELECT day.activity_date, coalesce(a.recipe_count,0) AS recipe_count,
                   coalesce(a.review_count,0) AS review_count
            FROM (SELECT (now() AT TIME ZONE 'Europe/Moscow')::date - 1 AS activity_date) day
            LEFT JOIN catalog_daily_activity a USING (activity_date)
        """).fetchone()
    directory.mkdir(parents=True, exist_ok=True)
    target = directory / f"catalog-{activity['activity_date']}.csv"
    with TemporaryDirectory(dir=directory, prefix='.catalog-') as work:
        temporary = Path(work) / target.name
        with temporary.open('w', newline='', encoding='utf-8-sig') as stream:
            writer = csv.DictWriter(stream, fieldnames=list(activity))
            writer.writeheader()
            writer.writerow(activity)
        temporary.replace(target)
    return target


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('directory', type=Path)
    print(export(parser.parse_args().directory))
