package rtgproads.terrain;

import net.minecraft.world.World;
import net.minecraft.world.gen.IChunkGenerator;

import rtg.world.biome.BiomeProviderRTG;
import rtg.world.gen.ChunkGeneratorRTG;

/**
 * 按世界 / 区块生成器挑一个 {@link TerrainSource}。
 *
 * <p>目前只认 RTGP-SkyRailway 的世界（RTG 世界类型）：
 * {@code ChunkGeneratorRTG} + {@code BiomeProviderRTG}。
 * RTGP-ChinaTerrain 的群系挂在同一套 RTG 世界类型上，自动命中这一条。
 */
public final class TerrainSources {

    private TerrainSources() {
    }

    /** 不认识的地形生成器返回 {@code null}（不铺路，也不报错）。 */
    public static TerrainSource forWorld(final World world, final IChunkGenerator generator) {
        if (generator instanceof ChunkGeneratorRTG
            && world.getBiomeProvider() instanceof BiomeProviderRTG) {
            return new RtgpTerrain((ChunkGeneratorRTG) generator);
        }
        return null;
    }
}
