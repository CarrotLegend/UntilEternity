package com.carrot123.until_eternity.entity;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/// `attack5`（great spin）的 jih 粒子扫掠判定。
///
/// `until_eternity:jih` 是 `emitter_local_space` + `emitter_transform_yz` 的 20x20 平面，
/// 挂在 `locator4` 上、局部偏移 `[0, 20, 0]`，平面沿局部 YZ 各展开 ±10 格。
/// `tools/generate_ocuream_jih.py` 以 1/80s 的密度把每帧四边形烘进
/// `data/until_eternity/ocuream_jih.json`（模型空间、格）；这里在运行时把四边形按
/// `(180 - yaw)` 绕 Y 旋转、平移到 boss 位置，再用「四边形 vs 实体包围盒」判定。
///
/// 服务端拿不到 GeckoLib 的骨骼矩阵，所以和 `OcureamSpearTrajectory` 一样走预烘焙数据。
final class OcureamJihSweep {
    private static final Map<String, OcureamJihSweep> CLIPS = load();
    private final Map<Integer, List<Vec3[]>> frames = new HashMap<>();

    static OcureamJihSweep get(String name) {
        return Objects.requireNonNull(CLIPS.get(name), name);
    }

    /// @param hit 本次招式已经命中过的目标（由调用方在 `strike` 时加入）
    List<LivingEntity> findHits(OcureamEntity boss, int tick, float yaw, Set<UUID> hit) {
        List<Vec3[]> quads = frames.get(tick);
        if (quads == null || quads.isEmpty()) {
            return List.of();
        }
        float angle = (180.0F - yaw) * Mth.DEG_TO_RAD;
        Vec3 origin = boss.position();
        AABB bounds = null;
        List<Vec3[]> world = new ArrayList<>(quads.size());
        for (Vec3[] quad : quads) {
            Vec3[] rotated = new Vec3[4];
            for (int i = 0; i < 4; i++) {
                rotated[i] = quad[i].yRot(angle).add(origin);
            }
            world.add(rotated);
            AABB quadBounds = new AABB(rotated[0], rotated[1]).minmax(new AABB(rotated[2], rotated[3]));
            bounds = bounds == null ? quadBounds : bounds.minmax(quadBounds);
        }
        List<LivingEntity> results = new ArrayList<>();
        for (LivingEntity target : boss.level().getEntitiesOfClass(LivingEntity.class, bounds.inflate(1.0D),
                entity -> entity != boss && entity.isAlive() && boss.canAttack(entity)
                        && !boss.isAlliedTo(entity) && !hit.contains(entity.getUUID())
                        && boss.getSensing().hasLineOfSight(entity)
                        && !(entity instanceof Player player && (player.isCreative() || player.isSpectator())))) {
            AABB box = target.getBoundingBox();
            for (Vec3[] quad : world) {
                if (quadHitsAabb(quad, box)) {
                    results.add(target);
                    break;
                }
            }
        }
        return results;
    }

    /// 四边形（q0 为起点，q0->q1、q0->q3 为两条边）与包围盒的相交测试。
    private static boolean quadHitsAabb(Vec3[] quad, AABB box) {
        for (Vec3 corner : quad) {
            if (box.contains(corner)) {
                return true;
            }
        }
        Vec3 u = quad[1].subtract(quad[0]);
        Vec3 v = quad[3].subtract(quad[0]);
        Vec3 normal = u.cross(v);
        if (normal.lengthSqr() < 1.0E-9D) {
            return false;
        }
        double plane = normal.dot(quad[0]);
        Vec3[] corners = {
                new Vec3(box.minX, box.minY, box.minZ), new Vec3(box.maxX, box.minY, box.minZ),
                new Vec3(box.minX, box.maxY, box.minZ), new Vec3(box.maxX, box.maxY, box.minZ),
                new Vec3(box.minX, box.minY, box.maxZ), new Vec3(box.maxX, box.minY, box.maxZ),
                new Vec3(box.minX, box.maxY, box.maxZ), new Vec3(box.maxX, box.maxY, box.maxZ)
        };
        int[][] edges = {
                {0, 1}, {0, 2}, {0, 4}, {1, 3}, {1, 5}, {2, 3},
                {2, 6}, {3, 7}, {4, 5}, {4, 6}, {5, 7}, {6, 7}
        };
        for (int[] edge : edges) {
            Vec3 a = corners[edge[0]];
            Vec3 b = corners[edge[1]];
            double da = normal.dot(a) - plane;
            double db = normal.dot(b) - plane;
            if (da * db > 0.0D) {
                continue;
            }
            double denominator = da - db;
            if (Math.abs(denominator) < 1.0E-12D) {
                if (insideQuad(a, quad, u, v)) {
                    return true;
                }
                continue;
            }
            if (insideQuad(a.lerp(b, da / denominator), quad, u, v)) {
                return true;
            }
        }
        return false;
    }

    private static boolean insideQuad(Vec3 point, Vec3[] quad, Vec3 u, Vec3 v) {
        double uu = u.lengthSqr();
        double vv = v.lengthSqr();
        if (uu < 1.0E-12D || vv < 1.0E-12D) {
            return false;
        }
        Vec3 w = point.subtract(quad[0]);
        double su = w.dot(u) / uu;
        double sv = w.dot(v) / vv;
        return su >= -1.0E-6D && su <= 1.0D + 1.0E-6D && sv >= -1.0E-6D && sv <= 1.0D + 1.0E-6D;
    }

    private static Map<String, OcureamJihSweep> load() {
        var stream = Objects.requireNonNull(OcureamJihSweep.class.getResourceAsStream(
                "/data/until_eternity/ocuream_jih.json"));
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            Map<String, OcureamJihSweep> clips = new HashMap<>();
            JsonParser.parseReader(reader).getAsJsonObject().entrySet().forEach(entry -> {
                OcureamJihSweep clip = new OcureamJihSweep();
                for (var element : entry.getValue().getAsJsonArray()) {
                    JsonArray sample = element.getAsJsonArray();
                    int tick = sample.get(0).getAsInt();
                    JsonArray values = sample.get(1).getAsJsonArray();
                    List<Vec3[]> quads = clip.frames.computeIfAbsent(tick, t -> new ArrayList<>());
                    // 每个点是一个 [x, y, z] 数组，每 4 个点组成一个四边形
                    for (int i = 0; i + 3 < values.size(); i += 4) {
                        Vec3[] quad = new Vec3[4];
                        for (int corner = 0; corner < 4; corner++) {
                            JsonArray point = values.get(i + corner).getAsJsonArray();
                            quad[corner] = new Vec3(point.get(0).getAsDouble(),
                                    point.get(1).getAsDouble(),
                                    point.get(2).getAsDouble());
                        }
                        quads.add(quad);
                    }
                }
                clips.put(entry.getKey(), clip);
            });
            return Map.copyOf(clips);
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read Ocuream jih sweep", exception);
        }
    }
}
