"""Check the exact files that the release workflow uploads."""

import hashlib
import json
import sys
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
DIST = ROOT / "dist"
MANIFEST = "kiosk-satellite-plugin.json"


def verify(version):
    source = json.loads((ROOT / MANIFEST).read_bytes())
    if source["id"] != "protect-alarm" or source["version"] != "0.0.0":
        raise ValueError("Check plugin ID and development version")
    if set(source["capabilities"]) != {"dashboard.card", "ha", "overlay"}:
        raise ValueError("Review any change to plugin permissions")
    source["version"] = version
    manifest = (DIST / MANIFEST).read_bytes()
    if json.loads(manifest) != source:
        raise ValueError("Release manifest differs from the tagged source")
    path = DIST / f"protect-alarm-{version}.zip"
    digest = hashlib.sha256(path.read_bytes()).hexdigest()
    if path.with_suffix(".zip.sha256").read_text() != f"{digest}  {path.name}\n":
        raise ValueError("Incorrect checksum or filename")
    assets = [
        "LICENSE",
        "assets/icon.png",
        "assets/cards/control.json",
        "assets/cards/overview.json",
    ]
    with ZipFile(path) as package:
        if package.testzip() or sorted(package.namelist()) != sorted(
            [*assets, MANIFEST, "plugin.jar"]
        ):
            raise ValueError("Unexpected plugin files")
        if package.read(MANIFEST) != manifest:
            raise ValueError("Archive and release manifests do not match")
        for file in assets:
            if package.read(file) != (ROOT / file).read_bytes():
                raise ValueError(f"Stale plugin file: {file}")
        with ZipFile(BytesIO(package.read("plugin.jar"))) as jar:
            if not jar.read("classes.dex").startswith(b"dex\n"):
                raise ValueError("Missing compiled Android plugin")
    print(f"Verified {path.name}, manifest and checksum")


if __name__ == "__main__":
    verify(sys.argv[1])
