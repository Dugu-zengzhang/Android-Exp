"""Verify every required course image against the original-archive SHA-256."""
import hashlib
import json
from pathlib import Path


def main():
    root = Path(__file__).resolve().parents[1]
    records = json.loads((root / "docs/assets-manifest.json").read_text(encoding="utf-8"))
    failures = []
    for record in records:
        path = root / record["path"]
        if not path.is_file() or hashlib.sha256(path.read_bytes()).hexdigest() != record["sha256"]:
            failures.append(record["path"])
    if failures:
        raise SystemExit("Missing or changed assets:\n" + "\n".join(failures))
    print(f"PASS: {len(records)} required course images match the original archives.")


if __name__ == "__main__":
    main()
