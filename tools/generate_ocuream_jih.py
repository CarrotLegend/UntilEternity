"""Bakes the per-frame quad of the ``until_eternity:jih`` particle emitted at
``locator4`` during ``attack5`` into ``data/until_eternity/ocuream_jih.json``.

The jih particle is ``emitter_local_space`` with ``offset = [0, 20, 0]`` and a
``20 x 20`` billboard, ``facing_camera_mode = emitter_transform_yz``.  In the
particle's local space that is a quad lying in the local YZ plane (normal local
X), centred 20 blocks above the locator and spanning +/-10 blocks on both axes.
The model is in 1/16 blocks, so the quad corners in model units are
``locator + (0, 16*(20 +/- 10), 16*(+/-10))``.

The runtime (``OcureamJihSweep``) rotates each quad by ``(180 - yaw)`` and adds
the boss position, exactly like the spear trajectory.
"""
import json
import math
import sys
from pathlib import Path

TOOLS = Path(__file__).resolve().parent
sys.path.insert(0, str(TOOLS))
import generate_ocuream_spear as spear

ROOT = spear.ROOT
ANIMATIONS = spear.ANIMATIONS

LOCATOR = None
LOCATOR_BONE = None
for bone in spear.GEOMETRY["minecraft:geometry"][0]["bones"]:
    if "locators" in bone and "locator4" in bone["locators"]:
        LOCATOR_BONE = bone["name"]
        LOCATOR = bone["locators"]["locator4"]
        break
if LOCATOR is None:
    raise SystemExit("locator4 not found")

OFFSET = 20.0  # blocks, locator-local Y
HALF = 10.0    # blocks; 20 x 20 billboard
RATE = 80      # samples per second
START, END = 0.25, 1.5

CORNERS = ((1, 1), (1, -1), (-1, -1), (-1, 1))


def quad(time):
    points = []
    for sy, sz in CORNERS:
        x = LOCATOR[0]
        y = LOCATOR[1] + 16.0 * (OFFSET + sy * HALF)
        z = LOCATOR[2] + 16.0 * (sz * HALF)
        points.append(spear.posed([x, y, z], LOCATOR_BONE, ANIMATIONS["attack5"]["bones"], time))
    return points


def main():
    times = [START + i / RATE for i in range(int((END - START) * RATE) + 1)]
    result = {}
    samples = []
    for time in times:
        tick = math.ceil(time * 20)
        samples.append([tick, quad(time)])
    # Merge all sub-tick samples of the same tick into one entry.
    merged = {}
    for tick, points in samples:
        merged.setdefault(tick, []).extend(points)
    result["attack5"] = [[tick, points] for tick, points in sorted(merged.items())]
    output = ROOT / "data/until_eternity/ocuream_jih.json"
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(json.dumps(result, separators=(",", ":")) + "\n", encoding="utf-8")
    print("wrote", output, "ticks:", len(result["attack5"]))
    for tick, points in result["attack5"][::8]:
        quads = [points[i:i + 4] for i in range(0, len(points), 4)]
        last = quads[-1]
        center = [sum(point[a] for point in last) / 4 for a in range(3)]
        print(f"tick {tick:3d} center=({center[0]:6.2f},{center[1]:6.2f},{center[2]:6.2f})"
              f" r={math.hypot(center[0], center[2]):5.2f} quads={len(quads)}")


if __name__ == "__main__":
    main()
