package rtgproads.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.world.World;

import rtg.world.gen.ChunkGeneratorRTG;

import rtgproads.RTGPRoadWorks;
import rtgproads.RoadConfig;
import rtgproads.build.RoadPaving;

/**
 * 每个区块的道路生成调度：收集与当前区块相交的路段，交给 RoadPaving。
 */
public final class ChunkRoads {

    private ChunkRoads() {
    }

    public static void build(final World world, final ChunkGeneratorRTG generator,
                             final int chunkX, final int chunkZ) {

        if (!RoadConfig.enabled()) {
            return;
        }
        if (world == null || world.provider == null || world.isRemote) {
            return;
        }
        if (world.provider.getDimension() != 0) {
            return;
        }
        if (!(world.getBiomeProvider() instanceof rtg.world.biome.BiomeProviderRTG)) {
            return;
        }

        final long seed;
        try {
            seed = RoadSalt.roadSeed(world);
        } catch (final Throwable t) {
            RTGPRoadWorks.LOGGER.error("[RTGP-RoadWorks] failed to load the road salt: {}", t);
            return;
        }

        try {
            final List<RoadEdge> near = RoadGraph.linksNear(seed, chunkX, chunkZ);

            final List<RoadEdge> spurs;
            if (RoadConfig.villageSpurs() && generator.isMapFeaturesEnabled()
                && generator.getChunkGenSettings().useVillages) {
                spurs = RoadGraph.villageSpurs(seed, chunkX, chunkZ,
                    world.getBiomeProvider(), generator.getChunkGenSettings().villageDistance);
            } else {
                spurs = Collections.emptyList();
            }

            final List<RoadEdge> main = crossing(near, chunkX, chunkZ);
            final List<RoadEdge> side = crossing(spurs, chunkX, chunkZ);
            if (main.isEmpty() && side.isEmpty()) {
                return;
            }

            for (int i = 0; i < main.size(); i++) {
                RoadPaving.pave(world, generator, main.get(i), chunkX, chunkZ, seed);
            }
            for (int i = 0; i < side.size(); i++) {
                RoadPaving.pave(world, generator, side.get(i), chunkX, chunkZ, seed);
            }
        } catch (final Throwable t) {
            RTGPRoadWorks.LOGGER.error("[RTGP-RoadWorks] road generation failed at chunk {},{}: {}",
                Integer.valueOf(chunkX), Integer.valueOf(chunkZ), t);
        }
    }

    private static List<RoadEdge> crossing(final List<RoadEdge> edges, final int chunkX, final int chunkZ) {

        if (edges == null || edges.isEmpty()) {
            return Collections.emptyList();
        }
        final List<RoadEdge> out = new ArrayList<RoadEdge>();
        for (int i = 0; i < edges.size(); i++) {
            final RoadEdge e = edges.get(i);
            if (e != null && e.intersectsChunk(chunkX, chunkZ)) {
                out.add(e);
            }
        }
        return out;
    }
}
