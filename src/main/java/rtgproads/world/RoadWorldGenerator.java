package rtgproads.world;

import java.util.Random;

import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.IWorldGenerator;

import rtg.world.biome.BiomeProviderRTG;
import rtg.world.gen.ChunkGeneratorRTG;

import rtgproads.RoadConfig;

/**
 * 世界生成入口（GameRegistry.registerWorldGenerator，weight 100）。
 *
 * <p>RTGP-SkyRailway 的 LatePopulatingChunk.populate 先跑 RTG 自己的 decorate，
 * 再调 GameRegistry.generateWorld，所以本类在 RTG 的装饰之后执行；
 * Genesis 的预生成（World.getChunkFromChunkCoords -> populate 链）也会走到这里。
 */
public final class RoadWorldGenerator implements IWorldGenerator {

    @Override
    public void generate(final Random random, final int chunkX, final int chunkZ,
                         final World world, final IChunkGenerator chunkGenerator,
                         final IChunkProvider chunkProvider) {

        if (world == null || world.isRemote || world.provider == null) {
            return;
        }
        if (world.provider.getDimension() != 0) {
            return;
        }
        if (!(chunkGenerator instanceof ChunkGeneratorRTG)) {
            return;
        }
        if (!(world.getBiomeProvider() instanceof BiomeProviderRTG)) {
            return;
        }
        if (!RoadConfig.enabled()) {
            return;
        }
        ChunkRoads.build(world, (ChunkGeneratorRTG) chunkGenerator, chunkX, chunkZ);
    }
}
