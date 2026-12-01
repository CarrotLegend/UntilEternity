import json
import math
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
ASSETS = ROOT / "assets/until_eternity"
GEOMETRY = json.loads((ASSETS / "geo/entity/ocuream.geo.json").read_text())
ANIMATIONS = json.loads((ASSETS / "animations/entity/ocuream.animation.json").read_text())["animations"]
BONES = {b["name"]: b for b in GEOMETRY["minecraft:geometry"][0]["bones"]}
WINDOWS = {"attack": [(0.500, 0.625)], "attack1": [(0.375, 0.4583), (0.65, 0.75)],
           "attack2": [(1.0833, 1.2083)],
           "attack4": [(0.500, 0.625), (0.9583, 1.25)],
           "attack5": [(0.5833, 1.25), (1.25, 1.9167)]}


def vector(frame, side):
    while isinstance(frame, dict):
        frame = frame.get(side, frame.get("vector", frame.get("post", frame.get("pre"))))
    return frame


def sample(channel, time, default):
    if channel is None:
        return default
    if isinstance(channel, list) or "vector" in channel:
        return vector(channel, "post")
    frames = []
    for key, value in sorted(channel.items(), key=lambda entry: float(entry[0])):
        time_key = float(key)
        if isinstance(value, dict) and "pre" in value:
            frames.append((max(0, time_key - 0.001), vector(value, "pre"), None))
        if not isinstance(value, dict) or "post" in value or "vector" in value:
            easing = value.get("easing", value.get("lerp_mode")) if isinstance(value, dict) else None
            frames.append((time_key, vector(value, "post"), easing))
    if time <= frames[0][0]:
        return frames[0][1]
    for i, ((start, a, _), (end, b, easing)) in enumerate(zip(frames, frames[1:])):
        if time < end:
            t = (time - start) / (end - start)
            if easing == "easeInBack":
                t = t * t * (2.70158 * t - 1.70158)
            elif easing == "easeOutCirc":
                t = math.sqrt(1 - (t - 1) ** 2)
            elif easing == "catmullrom":
                p = a
                q = frames[min(len(frames) - 1, i + 2)][1]
                return [0.5 * (2*y + (-x+z)*t + (2*x-5*y+4*z-w)*t*t
                               + (-x+3*y-3*z+w)*t*t*t) for x,y,z,w in zip(p,a,b,q)]
            return [x + (y - x) * t for x, y in zip(a, b)]
    return frames[-1][1]


def mirror(v):
    return (-v[0], v[1], v[2])


def add(a, b):
    return tuple(x + y for x, y in zip(a, b))


def transform(point, pivot, rotation, scale=(1, 1, 1), offset=(0, 0, 0)):
    x, y, z = [(v - p) * s for v, p, s in zip(point, pivot, scale)]
    rx, ry, rz = map(math.radians, (-rotation[0], -rotation[1], rotation[2]))
    y, z = y*math.cos(rx)-z*math.sin(rx), y*math.sin(rx)+z*math.cos(rx)
    x, z = x*math.cos(ry)+z*math.sin(ry), -x*math.sin(ry)+z*math.cos(ry)
    x, y = x*math.cos(rz)-y*math.sin(rz), x*math.sin(rz)+y*math.cos(rz)
    return add(add((x, y, z), pivot), offset)


def posed(point, name, channels, time):
    while name:
        bone = BONES[name]
        keys = channels.get(name, {})
        point = transform(point, mirror(bone.get("pivot", (0, 0, 0))),
                          add(bone.get("rotation", (0, 0, 0)), sample(keys.get("rotation"), time, (0, 0, 0))),
                          sample(keys.get("scale"), time, (1, 1, 1)),
                          mirror(sample(keys.get("position"), time, (0, 0, 0))))
        name = bone.get("parent")
    return [round(v / 16 + (0.01 if axis == 1 else 0), 5) for axis, v in enumerate(point)]


def blade():
    for name, bone in BONES.items():
        parent = name
        while parent and parent != "SPEAR":
            parent = BONES[parent].get("parent")
        if not parent:
            continue
        for cube in bone.get("cubes", []):
            origin, size = cube["origin"], cube["size"]
            if origin[1] < 50 or size[1] > 16 or max(size) == 0:
                continue
            center = add(origin, tuple(v / 2 for v in size))
            axis = max(range(3), key=size.__getitem__)
            ends = []
            for sign in (-1, 1):
                point = list(center)
                point[axis] += sign * size[axis] / 2
                ends.append(transform(mirror(point), mirror(cube.get("pivot", (0, 0, 0))),
                                      cube.get("rotation", (0, 0, 0))))
            radius = math.hypot(*(size[i] / 2 for i in range(3) if i != axis)) / 16
            yield name, ends, round(radius, 5)


def main():
    parts = list(blade())
    result = {}
    for name, windows in WINDOWS.items():
        clip = ANIMATIONS[name]
        samples = []
        for start, end in windows:
            times = sorted({start, end, *(i / 80 for i in range(math.ceil(start * 80), math.floor(end * 80) + 1))})
            frames = [
                [[*posed(a, bone, clip["bones"], t), *posed(b, bone, clip["bones"], t), radius]
                 for bone, (a, b), radius in parts]
                for t in times
            ]
            for previous_time, t, previous, current in zip(times, times[1:], frames, frames[1:]):
                if any(math.dist(a[:6], b[:6]) > 0.0001 for a, b in zip(previous, current)):
                    tick = math.ceil(t * 20)
                    samples.append([tick, round(previous_time * 20 - tick + 1, 5),
                                    round(t * 20 - tick + 1, 5), previous, current])
        result[name] = samples
    output = ROOT / "data/until_eternity/ocuream_spear.json"
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(json.dumps(result, separators=(",", ":")) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
