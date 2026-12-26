package rtgproads.build;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import rtg.world.gen.ChunkGeneratorRTG;
import rtg.world.gen.SkyRailwaySupport;

import rtgproads.RoadConfig;
import rtgproads.terrain.ElevationProfile;
import rtgproads.terrain.HeightField;
import rtgproads.world.RoadEdge;

/**
 * 把一条落在当前区块里的路段铺成方块。
 *
 * <p>规矩：
 * <ul>
 *   <li>只写本区块的 16x16；</li>
 *   <li>高度一律来自 {@link ElevationProfile}（纯数学地形）；</li>
 *   <li>障碍物（人造方块 / 结构）不覆盖，跳过这一列；</li>
 *   <li>树、叶子、草这些天然植被可以清理。</li>
 * </ul>
 */
public final class RoadPaving {

    /** 桥面高出地形多少格时，桥面两侧加栏杆。 */
    private static final int RAILING_RISE = 3;

    /** 水面以下统一当这个高度，于是跨海自动变桥。 */
    private static final int SEA_FLOOR = 62;

    /** 树冠向上最多扫多少格。 */
    private static final int CANOPY_SCAN = 24;

    /** 允许被道路替换的天然地表方块。 */
    private static final Set<Block> TERRAIN = new HashSet<Block>(Arrays.asList(
        Blocks.GRASS, Blocks.DIRT, Blocks.STONE, Blocks.GRAVEL, Blocks.SAND,
        Blocks.SANDSTONE, Blocks.RED_SANDSTONE, Blocks.CLAY, Blocks.SNOW_LAYER,
        Blocks.ICE, Blocks.PACKED_ICE, Blocks.SNOW, Blocks.MYCELIUM,
        Blocks.HARDENED_CLAY, Blocks.STAINED_HARDENED_CLAY,
        Blocks.WATER, Blocks.FLOWING_WATER, Blocks.LAVA, Blocks.FLOWING_LAVA
    ));

    /** 可以清理掉的天然植被。 */
    private static final Set<Block> PLANTS = new HashSet<Block>(Arrays.asList(
        Blocks.LOG, Blocks.LOG2, Blocks.LEAVES, Blocks.LEAVES2,
        Blocks.TALLGRASS, Blocks.YELLOW_FLOWER, Blocks.RED_FLOWER, Blocks.DOUBLE_PLANT,
        Blocks.DEADBUSH, Blocks.CACTUS, Blocks.VINE, Blocks.REEDS, Blocks.WATERLILY,
        Blocks.BROWN_MUSHROOM, Blocks.RED_MUSHROOM, Blocks.PUMPKIN, Blocks.MELON_BLOCK
    ));

    private RoadPaving() {
    }

    public static void pave(final World world, final ChunkGeneratorRTG generator,
                            final RoadEdge edge, final int chunkX, final int chunkZ,
                            final long roadSeed) {

        if (!edge.intersectsChunk(chunkX, chunkZ)) {
            return;
        }

        final float[] profile = ElevationProfile.get(edge, world, generator, roadSeed);
        final int n = profile.length;
        if (n < 2) {
            return;
        }

        final int half = Math.max(0, RoadConfig.width() / 2);
        final int maxY = SkyRailwaySupport.buildHeight() - 1;
        final int pillarEvery = Math.max(1, RoadConfig.bridgePillarSpacing());
        final double[] pt = new double[2];

        for (int i = 0; i < n; i++) {
            edge.point(i / (double) (n - 1), pt);
            final int x = (int) Math.round(pt[0]);
            final int z = (int) Math.round(pt[1]);

            int y = Math.round(profile[i]);
            if (y < 3) {
                y = 3;
            }
            if (y > maxY - 4) {
                y = maxY - 4;
            }

            final boolean slab = i > 0 && Math.round(profile[i - 1]) != y;
            final boolean pillar = (i % pillarEvery) == 0;

            if (i > 0) {
                edge.point((i - 1) / (double) (n - 1), pt);
                final int px = (int) Math.round(pt[0]);
                final int pz = (int) Math.round(pt[1]);
                int py = Math.round(profile[i - 1]);
                if (py < 3) {
                    py = 3;
                }
                if (py > maxY - 4) {
                    py = maxY - 4;
                }
                final int steps = Math.max(Math.abs(x - px), Math.abs(z - pz));
                for (int k = 1; k < steps; k++) {
                    final int ix = px + (int) Math.round((x - px) * (k / (double) steps));
                    final int iz = pz + (int) Math.round((z - pz) * (k / (double) steps));
                    final int iy = py + (int) Math.round((y - py) * (k / (double) steps));
                    disc(world, generator, ix, iz, iy, false, false, half, chunkX, chunkZ);
                }
            }

            disc(world, generator, x, z, y, slab, pillar, half, chunkX, chunkZ);
        }
    }

    /** 以 (x,z) 为圆心、半径 half 的圆形路面，只写当前区块。 */
    private static void disc(final World world, final ChunkGeneratorRTG generator,
                             final int x, final int z, final int y,
                             final boolean slab, final boolean pillar,
                             final int half, final int chunkX, final int chunkZ) {

        if (x + half < chunkX * 16 || x - half > chunkX * 16 + 15) {
            return;
        }
        if (z + half < chunkZ * 16 || z - half > chunkZ * 16 + 15) {
            return;
        }

        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                if (dx * dx + dz * dz > half * half + half) {
                    continue;
                }
                final int bx = x + dx;
                final int bz = z + dz;
                if ((bx >> 4) != chunkX || (bz >> 4) != chunkZ) {
                    continue;
                }
                column(world, generator, bx, bz, y, slab && dx == 0 && dz == 0,
                    pillar, half, dx, dz);
            }
        }
    }

    private static void column(final World world, final ChunkGeneratorRTG generator,
                               final int x, final int z, final int y,
                               final boolean slab, final boolean pillar,
                               final int half, final int dx, final int dz) {

        final int maxY = SkyRailwaySupport.buildHeight() - 1;
        if (y < 3 || y > maxY - 4) {
            return;
        }

        int ground = Math.round(HeightField.heightAt(world, generator, x, z));
        if (!solid(world, x, ground, z)) {
            ground = groundBelow(world, x, ground, z);
            if (ground < 0) {
                return;
            }
        }
        final int terrain = Math.max(ground, SEA_FLOOR);
        final int depth = terrain - y;
        final int rise = y - terrain;
        final boolean overWater = ground < terrain;

        if (depth > RoadConfig.maxTunnel()) {
            return;
        }

        final int clearTop = depth > RoadConfig.maxCut()
            ? Math.min(y + 3, maxY)
            : Math.min(terrain, maxY);

        // 1) 障碍检查：y..clearTop 之间只能有天然地表 / 可清理植被 / 空气
        for (int yy = y; yy <= clearTop; yy++) {
            final BlockPos pos = new BlockPos(x, yy, z);
            final IBlockState state = world.getBlockState(pos);
            final Block block = state.getBlock();
            if (block.isAir(state, world, pos)) {
                continue;
            }
            if (TERRAIN.contains(block) || PLANTS.contains(block)) {
                continue;
            }
            return;
        }

        // 2) 清理路面以上（到 clearTop）
        for (int yy = y + 1; yy <= clearTop; yy++) {
            final BlockPos pos = new BlockPos(x, yy, z);
            if (!world.isAirBlock(pos)) {
                world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
            }
        }

        // 3) 树冠：clearTop 以上若还是可清理的，继续清，直到空气或不可清理
        final int canopyTop = Math.min(maxY, clearTop + CANOPY_SCAN);
        for (int yy = clearTop + 1; yy <= canopyTop; yy++) {
            final BlockPos pos = new BlockPos(x, yy, z);
            final IBlockState state = world.getBlockState(pos);
            if (state.getBlock().isAir(state, world, pos)) {
                break;
            }
            if (!PLANTS.contains(state.getBlock())) {
                break;
            }
            world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
        }

        final IBlockState surface = RoadPalette.top(world, x, z, y);
        final IBlockState top = slab ? Blocks.STONE_SLAB.getDefaultState() : surface;
        world.setBlockState(new BlockPos(x, y, z), top, 2);

        final IBlockState base = RoadPalette.base(world, x, z);
        final boolean bridge = rise > RoadConfig.maxFill() || overWater;

        if (bridge) {
            final BlockPos soffit = new BlockPos(x, y - 1, z);
            if (airOrLiquid(world, soffit)) {
                world.setBlockState(soffit, base, 2);
            }
            if (pillar) {
                for (int yy = y - 2; yy > ground; yy--) {
                    final BlockPos pos = new BlockPos(x, yy, z);
                    if (airOrLiquid(world, pos)) {
                        world.setBlockState(pos, base, 2);
                    }
                }
            }
        } else if (rise > 0) {
            for (int yy = y - 1; yy > terrain; yy--) {
                final BlockPos pos = new BlockPos(x, yy, z);
                if (airOrLiquid(world, pos)) {
                    world.setBlockState(pos, base, 2);
                }
            }
        } else {
            for (int yy = y - 1; yy >= y - 2 && yy > 0; yy--) {
                final BlockPos pos = new BlockPos(x, yy, z);
                if (airOrLiquid(world, pos)) {
                    world.setBlockState(pos, base, 2);
                }
            }
        }

        if ((bridge || rise > RAILING_RISE) && half >= 2
            && (Math.abs(dx) == half || Math.abs(dz) == half)) {
            world.setBlockState(new BlockPos(x, y + 1, z),
                Blocks.OAK_FENCE.getDefaultState(), 2);
        }
    }

    private static boolean airOrLiquid(final World world, final BlockPos pos) {
        final IBlockState state = world.getBlockState(pos);
        return state.getBlock().isAir(state, world, pos) || state.getMaterial().isLiquid();
    }

    private static boolean solid(final World world, final int x, final int y, final int z) {
        return world.getBlockState(new BlockPos(x, y, z)).getMaterial().isSolid();
    }

    private static int groundBelow(final World world, final int x, final int startY, final int z) {
        final int lowest = Math.max(1, startY - 48);
        for (int yy = startY; yy >= lowest; yy--) {
            if (solid(world, x, yy, z)) {
                return yy;
            }
        }
        return -1;
    }
}
