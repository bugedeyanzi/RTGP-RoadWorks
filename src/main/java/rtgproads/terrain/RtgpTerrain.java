package rtgproads.terrain;

import net.minecraft.world.World;

import rtg.world.gen.ChunkGeneratorRTG;
import rtg.world.gen.SkyRailwaySupport;

/**
 * RTGP-SkyRailway 的地形源：高度来自 {@code ChunkGeneratorRTG#getLandscape}（纯数学地形），
 * 高度上限来自 {@link SkyRailwaySupport#buildHeight()}。
 *
 * <p>RTGP-ChinaTerrain 的扩展群系（横断山脉、川中丘陵……）的 TerrainBase 就是在
 * {@code getLandscape} 里算进 {@code landscape.noise} 的，所以这里不用区分。
 */
public final class RtgpTerrain implements TerrainSource {

    private final ChunkGeneratorRTG generator;

    public RtgpTerrain(final ChunkGeneratorRTG generator) {
        this.generator = generator;
    }

    @Override
    public float heightAt(final World world, final int x, final int z) {
        return HeightField.heightAt(world, generator, x, z);
    }

    @Override
    public int maxY(final World world) {
        return SkyRailwaySupport.buildHeight();
    }

    @Override
    public boolean villageSpurs(final World world) {
        return generator.isMapFeaturesEnabled() && generator.getChunkGenSettings().useVillages;
    }

    @Override
    public int villageDistance() {
        return generator.getChunkGenSettings().villageDistance;
    }
}
