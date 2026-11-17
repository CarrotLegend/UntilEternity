package com.carrot123.until_eternity.entity;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class OcureamSpearTrajectory {
    private static final Map<String, OcureamSpearTrajectory> CLIPS = load();
    private final Map<Integer, List<Sample>> frames = new HashMap<>();
    private double reach;

    static OcureamSpearTrajectory get(String name) {
        return Objects.requireNonNull(CLIPS.get(name), name);
    }

    double reach() {
        return reach;
    }

    List<LivingEntity> findHits(OcureamEntity boss, int tick, Vec3 previousOrigin, float yaw, Set<UUID> hit) {
        List<Sample> frame = frames.get(tick);
        if (frame == null) {
            return List.of();
        }
        float angle = (180.0F - yaw) * Mth.DEG_TO_RAD;
        Vec3 origin = boss.position();
        Vec3 forward = Vec3.directionFromRotation(0.0F, yaw);
        List<Sweep> world = new ArrayList<>(frame.size());
        AABB bounds = null;
        for (Sample sample : frame) {
            Sweep local = sample.sweep;
            Sweep sweep = new Sweep(local.before.world(previousOrigin.lerp(origin, sample.start), angle),
                    local.after.world(previousOrigin.lerp(origin, sample.end), angle));
            world.add(sweep);
            bounds = bounds == null ? sweep.bounds() : bounds.minmax(sweep.bounds());
        }
        List<LivingEntity> results = new ArrayList<>();
        for (LivingEntity target : boss.level().getEntitiesOfClass(LivingEntity.class, bounds,
                target -> target != boss && target.isAlive() && boss.canAttack(target)
                        && !boss.isAlliedTo(target) && !hit.contains(target.getUUID())
                        && target.position().subtract(origin).dot(forward) > 0.0D
                        && !(target instanceof Player player
                        && (player.isCreative() || player.isSpectator())))) {
            if (!boss.getSensing().hasLineOfSight(target)) {
                continue;
            }
            for (Sweep sweep : world) {
                Vec3 point = sweep.intersect(target.getBoundingBox());
                if (point != null && boss.level().clip(new ClipContext(boss.getEyePosition(), point,
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, boss)).getType() == HitResult.Type.MISS) {
                    results.add(target);
                    break;
                }
            }
        }
        return results;
    }

    private static Map<String, OcureamSpearTrajectory> load() {
        var stream = Objects.requireNonNull(OcureamSpearTrajectory.class.getResourceAsStream(
                "/data/until_eternity/ocuream_spear.json"));
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            Map<String, OcureamSpearTrajectory> clips = new HashMap<>();
            JsonParser.parseReader(reader).getAsJsonObject().entrySet().forEach(entry -> {
                OcureamSpearTrajectory clip = new OcureamSpearTrajectory();
                for (var element : entry.getValue().getAsJsonArray()) {
                    JsonArray sample = element.getAsJsonArray();
                    List<Sample> frame = clip.frames.computeIfAbsent(sample.get(0).getAsInt(),
                            tick -> new ArrayList<>());
                    double start = sample.get(1).getAsDouble();
                    double end = sample.get(2).getAsDouble();
                    JsonArray before = sample.get(3).getAsJsonArray();
                    JsonArray after = sample.get(4).getAsJsonArray();
                    for (int i = 0; i < before.size(); i++) {
                        Blade from = Blade.read(before.get(i).getAsJsonArray());
                        Blade to = Blade.read(after.get(i).getAsJsonArray());
                        frame.add(new Sample(start, end, new Sweep(from, to)));
                        clip.reach = Math.max(clip.reach, Math.max(-from.a.z, -from.b.z) + from.radius);
                        clip.reach = Math.max(clip.reach, Math.max(-to.a.z, -to.b.z) + to.radius);
                    }
                }
                clips.put(entry.getKey(), clip);
            });
            return Map.copyOf(clips);
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read Ocuream spear trajectory", exception);
        }
    }

    private record Sample(double start, double end, Sweep sweep) {
    }

    private record Blade(Vec3 a, Vec3 b, double radius) {
        static Blade read(JsonArray values) {
            return new Blade(point(values, 0), point(values, 3), values.get(6).getAsDouble());
        }

        private static Vec3 point(JsonArray values, int offset) {
            return new Vec3(values.get(offset).getAsDouble(), values.get(offset + 1).getAsDouble(),
                    values.get(offset + 2).getAsDouble());
        }

        Blade world(Vec3 origin, float angle) {
            return new Blade(a.yRot(angle).add(origin), b.yRot(angle).add(origin), radius);
        }
    }

    private record Sweep(Blade before, Blade after) {
        AABB bounds() {
            return new AABB(before.a, before.b).minmax(new AABB(after.a, after.b)).inflate(after.radius);
        }

        Vec3 intersect(AABB target) {
            if (!bounds().intersects(target)) {
                return null;
            }
            AABB expanded = target.inflate(after.radius);
            double travel = Math.max(before.a.distanceTo(after.a), before.b.distanceTo(after.b));
            int steps = Math.max(1, Mth.ceil(travel / Math.max(0.02D, after.radius)));
            for (int i = 0; i <= steps; i++) {
                double fraction = (double) i / steps;
                Vec3 a = before.a.lerp(after.a, fraction);
                Vec3 b = before.b.lerp(after.b, fraction);
                Vec3 intersection = expanded.contains(a) ? a : expanded.clip(a, b).orElse(null);
                if (intersection != null) {
                    return new Vec3(Mth.clamp(intersection.x, target.minX, target.maxX),
                            Mth.clamp(intersection.y, target.minY, target.maxY),
                            Mth.clamp(intersection.z, target.minZ, target.maxZ));
                }
            }
            return null;
        }
    }
}
