package rtgproads.world;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Random;

import net.minecraft.world.biome.BiomeProvider;
import net.minecraft.world.gen.structure.MapGenVillage;

import rtgproads.RoadConfig;

/**
 * 路网（纯函数）：抖动网格上的「最近邻连接图」。
 *
 * <p>每个网格点 (i, j) 放一个带抖动的节点，连到 3x3 邻域里最近的 LINKS 个节点；
 * 每条边再由 {@code prune} 概率随机删掉。所有结果只依赖 (roadSeed, 坐标)，
 * 无状态，不依赖区块加载顺序，也不落盘。
 *
 * <p>roadSeed = 世界种子 ^ 存档盐（见 {@link RoadSalt}）。
 */
public final class RoadGraph {

    /** 每个节点连最近的几个邻居。 */
    private static final int LINKS = 3;

    /** 原版村庄选点的盐（MapGenVillage 同款常量）。 */
    private static final int VILLAGE_SALT = 10387312;

    private RoadGraph() {
    }

    /** 64 位混合（splitmix64 风格）：同样的输入 -> 相同的结果。 */
    public static long mix(final long a, final long b, final long c) {
        long z = a * 0x9E3779B97F4A7C15L + b * 0xC2B2AE3D27D4EB4FL + c * 0x165667B19E3779F9L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    private static long siteId(final int i, final int j) {
        return ((long) i << 32) ^ (j & 0xFFFFFFFFL);
    }

    /** 网格点 (i,j) 的节点 X 坐标（按 seed 抖动）。 */
    public static double siteX(final long seed, final int i, final int j) {
        final double step = RoadConfig.spacing();
        final Random rnd = new Random(mix(seed, i, j) ^ 0x51ED270B3L);
        return (i + 0.5D) * step + (rnd.nextDouble() * 2.0D - 1.0D) * RoadConfig.jitter() * step;
    }

    /** 网格点 (i,j) 的节点 Z 坐标（按 seed 抖动）。 */
    public static double siteZ(final long seed, final int i, final int j) {
        final double step = RoadConfig.spacing();
        final Random rnd = new Random(mix(seed, i, j) ^ 0x2545F4914F6CDD1DL);
        return (j + 0.5D) * step + (rnd.nextDouble() * 2.0D - 1.0D) * RoadConfig.jitter() * step;
    }

    /** 可能穿过某区块的全部主干路段（候选，还要 intersectsChunk 粗筛）。 */
    public static List<RoadEdge> linksNear(final long seed, final int chunkX, final int chunkZ) {

        final double step = RoadConfig.spacing();
        final double margin = step * 2.0D + 32.0D;
        final double bx = chunkX * 16.0D;
        final double bz = chunkZ * 16.0D;

        final int i0 = (int) Math.floor((bx - margin) / step);
        final int i1 = (int) Math.floor((bx + 16.0D + margin) / step);
        final int j0 = (int) Math.floor((bz - margin) / step);
        final int j1 = (int) Math.floor((bz + 16.0D + margin) / step);

        final LinkedHashMap<Long, RoadEdge> seen = new LinkedHashMap<Long, RoadEdge>();
        for (int i = i0; i <= i1; i++) {
            for (int j = j0; j <= j1; j++) {
                linksFromSite(seed, i, j, seen);
            }
        }
        return new ArrayList<RoadEdge>(seen.values());
    }

    private static void linksFromSite(final long seed, final int i, final int j,
                                      final LinkedHashMap<Long, RoadEdge> out) {

        final double ax = siteX(seed, i, j);
        final double az = siteZ(seed, i, j);

        final double[] d2 = new double[8];
        final int[] ni = new int[8];
        final int[] nj = new int[8];
        int n = 0;
        for (int di = -1; di <= 1; di++) {
            for (int dj = -1; dj <= 1; dj++) {
                if (di == 0 && dj == 0) {
                    continue;
                }
                final double bx = siteX(seed, i + di, j + dj);
                final double bz = siteZ(seed, i + di, j + dj);
                d2[n] = (bx - ax) * (bx - ax) + (bz - az) * (bz - az);
                ni[n] = i + di;
                nj[n] = j + dj;
                n++;
            }
        }

        // 部分选择排序：把最近的 LINKS 个挪到前面
        for (int a = 0; a < LINKS && a < n; a++) {
            int best = a;
            for (int b = a + 1; b < n; b++) {
                if (d2[b] < d2[best]) {
                    best = b;
                }
            }
            final double td = d2[a]; d2[a] = d2[best]; d2[best] = td;
            final int ti = ni[a]; ni[a] = ni[best]; ni[best] = ti;
            final int tj = nj[a]; nj[a] = nj[best]; nj[best] = tj;
        }

        final long idA = siteId(i, j);
        for (int a = 0; a < LINKS && a < n; a++) {
            final long idB = siteId(ni[a], nj[a]);
            if (idA >= idB) {
                continue; // 每条边只由 id 小的一端建立 -> 天然去重
            }
            final long key = linkKey(idA, idB);
            if (out.containsKey(key)) {
                continue;
            }
            final Random rnd = new Random(key ^ seed);
            if (rnd.nextDouble() < RoadConfig.prune()) {
                continue;
            }

            final double bx = siteX(seed, ni[a], nj[a]);
            final double bz = siteZ(seed, ni[a], nj[a]);
            final double dx = bx - ax;
            final double dz = bz - az;
            final double len = Math.max(1.0E-4D, Math.sqrt(dx * dx + dz * dz));
            final double bend = (rnd.nextDouble() * 2.0D - 1.0D) * RoadConfig.meander() * len;

            out.put(key, new RoadEdge(key, ax, az, bx, bz,
                (ax + bx) * 0.5D - dz / len * bend,
                (az + bz) * 0.5D + dx / len * bend,
                false));
        }
    }

    private static long linkKey(final long a, final long b) {
        return a < b
            ? a * 0x9E3779B97F4A7C15L ^ (b + 0x165667B19E3779F9L)
            : b * 0x9E3779B97F4A7C15L ^ (a + 0x165667B19E3779F9L);
    }

    /** 村庄候选点 -> 最近路网节点的支线。 */
    public static List<RoadEdge> villageSpurs(final long seed, final int chunkX, final int chunkZ,
                                              final BiomeProvider provider, final int villageSpacing) {

        final List<RoadEdge> out = new ArrayList<RoadEdge>();
        if (provider == null) {
            return out;
        }

        final int spacingChunks = Math.max(8, villageSpacing);
        final int cellX = Math.floorDiv(chunkX, spacingChunks);
        final int cellZ = Math.floorDiv(chunkZ, spacingChunks);

        final double reachLen = RoadConfig.spurMaxLength() * (1.0D + 0.4D * RoadConfig.meander());
        final int reach = Math.max(1, (int) Math.ceil(reachLen / (spacingChunks * 16.0D)));

        for (int di = -reach; di <= reach; di++) {
            for (int dj = -reach; dj <= reach; dj++) {
                final RoadEdge e = villageSpurFor(seed, cellX + di, cellZ + dj, provider, spacingChunks);
                if (e != null) {
                    out.add(e);
                }
            }
        }
        return out;
    }

    private static RoadEdge villageSpurFor(final long seed, final int cellX, final int cellZ,
                                           final BiomeProvider provider, final int villageSpacing) {

        final Random vr = new Random(cellX * 341873128712L + cellZ * 132897987541L + seed + VILLAGE_SALT);
        final int span = Math.max(1, villageSpacing - 8);
        final int ccx = cellX * villageSpacing + vr.nextInt(span);
        final int ccz = cellZ * villageSpacing + vr.nextInt(span);
        final int vx = ccx * 16 + 8;
        final int vz = ccz * 16 + 8;

        final double step = RoadConfig.spacing();
        final int ci = (int) Math.floor(vx / step);
        final int cj = (int) Math.floor(vz / step);

        double best = Double.MAX_VALUE;
        int bi = ci;
        int bj = cj;
        for (int i = ci - 1; i <= ci + 1; i++) {
            for (int j = cj - 1; j <= cj + 1; j++) {
                final double nx = siteX(seed, i, j);
                final double nz = siteZ(seed, i, j);
                final double d = (nx - vx) * (nx - vx) + (nz - vz) * (nz - vz);
                if (d < best) {
                    best = d;
                    bi = i;
                    bj = j;
                }
            }
        }
        if (Math.sqrt(best) > RoadConfig.spurMaxLength()) {
            return null;
        }

        final Random pick = new Random(mix(seed, cellX, cellZ) ^ 0x5DEECE66DL);
        if (pick.nextDouble() > 0.75D) {
            return null;
        }
        if (!provider.areBiomesViable(vx, vz, 0, MapGenVillage.VILLAGE_SPAWN_BIOMES)) {
            return null;
        }

        final double bx = siteX(seed, bi, bj);
        final double bz = siteZ(seed, bi, bj);
        final double dx = bx - vx;
        final double dz = bz - vz;
        final double len = Math.max(1.0E-4D, Math.sqrt(dx * dx + dz * dz));
        final double bend = (pick.nextDouble() * 2.0D - 1.0D) * (RoadConfig.meander() * 0.4D) * len;

        final long key = linkKey(siteId(cellX, cellZ) ^ 0x5F356495L, siteId(bi, bj));
        return new RoadEdge(key, vx, vz, bx, bz,
            (vx + bx) * 0.5D - dz / len * bend,
            (vz + bz) * 0.5D + dx / len * bend,
            true);
    }
}
