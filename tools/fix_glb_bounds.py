"""Repair glTF accessor min/max written as raw integer values for normalized accessors.

The chess GLB assets store POSITION as normalized SHORT (componentType 5122) but
their accessor min/max hold the raw int16 values instead of the decoded floats.
glTF requires min/max in decoded component values; gltfio builds the asset
bounding box from them, so the raw values inflate the box ~32767x and any
fit-to-view normalization shrinks the model to invisibility.
"""
import json
import struct
import sys
from pathlib import Path

DIVISORS = {5120: 127, 5121: 255, 5122: 32767, 5123: 65535}


def fix_glb(path: Path) -> bool:
    data = path.read_bytes()
    magic, version, total = struct.unpack_from("<III", data, 0)
    if magic != 0x46546C67:
        raise ValueError(f"{path}: not a GLB file")
    chunks = []
    offset = 12
    while offset < total:
        length, kind = struct.unpack_from("<II", data, offset)
        chunks.append((kind, data[offset + 8:offset + 8 + length]))
        offset += 8 + length
    changed = False
    rebuilt = []
    for kind, payload in chunks:
        if kind == 0x4E4F534A:
            doc = json.loads(payload)
            for accessor in doc.get("accessors", []):
                if not accessor.get("normalized"):
                    continue
                divisor = DIVISORS.get(accessor["componentType"])
                if divisor is None:
                    continue
                for key in ("min", "max"):
                    values = accessor.get(key)
                    if values is None:
                        continue
                    fixed = [v / divisor for v in values]
                    if fixed != values:
                        accessor[key] = fixed
                        changed = True
            payload = json.dumps(doc, separators=(",", ":")).encode("utf-8")
            payload += b" " * (-len(payload) % 4)
        rebuilt.append((kind, payload))
    if not changed:
        return False
    body = b"".join(struct.pack("<II", len(payload), kind) + payload for kind, payload in rebuilt)
    path.write_bytes(struct.pack("<III", magic, version, 12 + len(body)) + body)
    return True


def main() -> None:
    directory = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("app/src/main/assets/models")
    for glb in sorted(directory.glob("*.glb")):
        print(f"{glb.name}: {'fixed' if fix_glb(glb) else 'already correct'}")


if __name__ == "__main__":
    main()