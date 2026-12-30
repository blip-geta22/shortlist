"""Worker entry point: poll the Postgres queue. No public HTTP endpoint.

Usage: DATABASE_URL=postgresql://... python -m shortlist_worker
"""

import os
import time


def main() -> None:
    import psycopg

    from .queue import process_one

    url = os.environ["DATABASE_URL"]
    poll_seconds = float(os.environ.get("POLL_SECONDS", "2"))
    with psycopg.connect(url) as conn:
        while True:
            outcome = process_one(conn)
            if outcome == "IDLE":
                time.sleep(poll_seconds)


if __name__ == "__main__":
    main()
