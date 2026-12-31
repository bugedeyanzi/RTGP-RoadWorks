package rtgproads.terrain;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.world.World;

import rtgproads.RoadConfig;
import rtgproads.world.RoadEdge;

/**
 * 路段的纵断面（走廊剖面）。
 *
 * <ol>
 *   <li>走廊采样：每个采样点在路面宽度内取最低的数学地形高度；</li>
 *   <li>三角滤波平滑；</li>
 *   <li>双向夹取：corridor - maxCut <= y <= corridor + maxFill；</li>
 *   <li>整段双向限坡（相邻采样点坡度 <= maxSlope）；</li>
 *   <li>重复 PASSES 次，最后压一次海平面下限。</li>
 * </ol>
 *
 * <p>整条路段一起算（顺序扫描），区块边界不会有台阶。
 *
 * <p><b>熔断</b>：算完再整段检查一次 —— 某处必须挖掉的深度（走廊中心地形 − 路面高度）
 * 超过 {@code maxTunnel}，或（配了 {@code maxRelief} 时）整段走廊落差超过 {@code maxRelief}，
 * 这一段直接作废（{@link #get} 返回 {@code null}），整条路都不铺。
 * 免得像 RTGP-ChinaTerrain 的横断山脉（脊线 ~400 格、谷底 ~83 格）那样，
 * 路被挖成一节一节的断头路。
 */
public final class ElevationProfile {

    private static final int CAP = 512;
    private static final int SMOOTH_RADIUS = 24;
    private static final int PASSES = 3;
    private static final float SEA = 63.0F;

    /** 熔断标记：缓存里存它表示「这一段不铺」。 */
    private static final float[] DEAD = new float[0];

    private static final Map<Long, float[]> CACHE =
        new LinkedHashMap<Long, float[]>(128, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(final Map.Entry<Long, float[]> eldest) {
                return size() > CAP;
            }
        };

    private ElevationProfile() {
    }

    /** 返回整段剖面；{@code null} 表示这段「熔断」不铺。 */
    public static synchronized float[] get(final RoadEdge edge, final World world,
                                           final TerrainSource terrain, final long roadSeed) {

        final long k = edge.key * 0x9E3779B97F4A7C15L ^ (roadSeed * 0xC2B2AE3D27D4EB4FL);
        float[] profile = CACHE.get(k);
        if (profile == null) {
            profile = compute(edge, world, terrain);
            if (profile == null) {
                profile = DEAD;
            }
            CACHE.put(k, profile);
        }
        return profile.length < 2 ? null : profile;
    }

    public static synchronized void clear() {
        CACHE.clear();
    }

    private static float[] compute(final RoadEdge edge, final World world,
                                   final TerrainSource terrain) {

        int n = (int) Math.ceil(edge.length()) + 1;
        if (n < 8) {
            n = 8;
        }
        if (n > 4096) {
            n = 4096;
        }

        final int half = Math.max(0, RoadConfig.width() / 2);
        final float[] corridor = new float[n];
        final float[] center = new float[n];
        final double[] pt = new double[2];

        for (int i = 0; i < n; i++) {
            final double t = i / (double) (n - 1);
            edge.point(t, pt);
            final int cx = (int) Math.round(pt[0]);
            final int cz = (int) Math.round(pt[1]);
            float min = terrain.heightAt(world, cx, cz);
            center[i] = Math.max(min, SEA);
            for (int o = -half; o <= half; o++) {
                for (int p = -half; p <= half; p++) {
                    if (o * o + p * p > half * half + half) {
                        continue;
                    }
                    final float h = terrain.heightAt(world, cx + o, cz + p);
                    if (h < min) {
                        min = h;
                    }
                }
            }
            corridor[i] = Math.max(min, SEA);
        }

        // 整段走廊落差（最高 − 最低）；maxRelief > 0 才检查。
        final int maxRelief = RoadConfig.maxRelief();
        if (maxRelief > 0) {
            float lo = corridor[0];
            float hi = corridor[0];
            for (int i = 1; i < n; i++) {
                if (corridor[i] < lo) {
                    lo = corridor[i];
                }
                if (corridor[i] > hi) {
                    hi = corridor[i];
                }
            }
            if (hi - lo > maxRelief) {
                return null;
            }
        }

        final float[] result = triangleBlur(corridor, SMOOTH_RADIUS);
        final float maxSlope = (float) RoadConfig.maxSlope();
        final float cut = RoadConfig.maxCut();
        final float fill = RoadConfig.maxFill();

        for (int pass = 0; pass < PASSES; pass++) {
            for (int i = 0; i < n; i++) {
                final float lo = corridor[i] - cut;
                final float hi = corridor[i] + fill;
                if (result[i] < lo) {
                    result[i] = lo;
                }
                if (result[i] > hi) {
                    result[i] = hi;
                }
            }
            clampSlope(result, maxSlope);
        }

        for (int i = 0; i < n; i++) {
            if (result[i] < SEA - 2.0F) {
                result[i] = SEA - 2.0F;
            }
        }

        // 熔断：整段里「必须挖掉的深度」超过 maxTunnel → 这段不铺。
        final int maxTunnel = RoadConfig.maxTunnel();
        final int maxY = terrain.maxY(world) - 1;
        for (int i = 0; i < n; i++) {
            int y = Math.round(result[i]);
            if (y < 3) {
                y = 3;
            }
            if (y > maxY - 4) {
                y = maxY - 4;
            }
            if (Math.round(center[i]) - y > maxTunnel) {
                return null;
            }
        }
        return result;
    }

    private static float[] triangleBlur(final float[] src, final int radius) {
        final int n = src.length;
        final float[] dst = new float[n];
        final int r = Math.min(radius, Math.max(1, (n - 1) / 2));
        for (int i = 0; i < n; i++) {
            float acc = 0.0F;
            float wsum = 0.0F;
            for (int d = -r; d <= r; d++) {
                int j = i + d;
                if (j < 0) {
                    j = 0;
                } else if (j >= n) {
                    j = n - 1;
                }
                final float w = r + 1 - Math.abs(d);
                acc += src[j] * w;
                wsum += w;
            }
            dst[i] = acc / wsum;
        }
        return dst;
    }

    private static void clampSlope(final float[] ys, final float maxSlope) {
        final int n = ys.length;
        final float s = Math.max(0.05F, maxSlope);
        for (int i = 1; i < n; i++) {
            final float hi = ys[i - 1] + s;
            final float lo = ys[i - 1] - s;
            if (ys[i] > hi) {
                ys[i] = hi;
            } else if (ys[i] < lo) {
                ys[i] = lo;
            }
        }
        for (int i = n - 2; i >= 0; i--) {
            final float hi = ys[i + 1] + s;
            final float lo = ys[i + 1] - s;
            if (ys[i] > hi) {
                ys[i] = hi;
            } else if (ys[i] < lo) {
                ys[i] = lo;
            }
        }
    }
}
