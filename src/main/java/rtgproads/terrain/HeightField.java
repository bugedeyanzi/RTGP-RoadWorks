package rtgproads.terrain;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;

import rtg.world.gen.ChunkGeneratorRTG;
import rtg.world.gen.ChunkLandscape;
import rtg.world.gen.SkyRailwaySupport;

/**
 * 数学地形高度查询（RTGP-SkyRailway 专用，由 {@link RtgpTerrain} 调用）。
 *
 * <p>只读 RTGP-SkyRailway 的 {@code getLandscape} 纯数学地形，
 * 不读世界里的方块（world.getHeight 会被树/村庄/湖改过，还会强制加载区块）。
 * 按区块缓存整列高度（16x16 float，1 KB / 区块）。
 */
public final class HeightField {

    private static final int CAP = 1024;

    private static final Map<Long, float[]> CACHE =
        new LinkedHashMap<Long, float[]>(256, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(final Map.Entry<Long, float[]> eldest) {
                return size() > CAP;
            }
        };

    private HeightField() {
    }

    private static long key(final long seed, final int cx, final int cz) {
        return ((long) cx << 32) ^ (cz & 0xFFFFFFFFL) ^ (seed * 0x9E3779B97F4A7C15L);
    }

    /** 世界坐标 (x, z) 处的地表高度，索引 (x & 15) * 16 + (z & 15)。 */
    public static synchronized float heightAt(final World world, final ChunkGeneratorRTG generator,
                                              final int x, final int z) {

        final int cx = x >> 4;
        final int cz = z >> 4;
        final long k = key(world.getSeed(), cx, cz);

        float[] column = CACHE.get(k);
        if (column == null) {
            final ChunkLandscape landscape =
                generator.getLandscape(world.getBiomeProvider(), new ChunkPos(cx, cz));
            column = SkyRailwaySupport.isActive(world)
                ? SkyRailwaySupport.scaledCopy(landscape.noise)
                : landscape.noise;
            CACHE.put(k, column);
        }
        return column[(x & 15) * 16 + (z & 15)];
    }

    public static synchronized void clear() {
        CACHE.clear();
    }
}
