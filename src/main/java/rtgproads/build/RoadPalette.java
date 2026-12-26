package rtgproads.build;

import net.minecraft.block.BlockStone;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

/**
 * 路面材质：按群系和海拔挑，和 RTG 的地表风格保持一致。
 */
public final class RoadPalette {

    /** 高山分界：高于这个高度改用安山岩。 */
    private static final int ALPINE_Y = 250;

    private RoadPalette() {
    }

    private static Biome biomeAt(final World world, final int x, final int z) {
        return world.getBiomeProvider().getBiome(new BlockPos(x, 0, z));
    }

    /** 路面（表层）方块。 */
    public static IBlockState top(final World world, final int x, final int z, final int y) {
        final Biome biome = biomeAt(world, x, z);

        if (biome == Biomes.SWAMPLAND || biome == Biomes.MUTATED_SWAMPLAND) {
            return Blocks.PLANKS.getDefaultState();
        }
        if (biome.isSnowyBiome()) {
            return Blocks.STONEBRICK.getDefaultState();
        }
        if (y > ALPINE_Y) {
            return Blocks.STONE.getDefaultState()
                .withProperty(BlockStone.VARIANT, BlockStone.EnumType.ANDESITE);
        }
        if (biome.getDefaultTemperature() >= 1.5F) {
            return Blocks.RED_SANDSTONE.getDefaultState();
        }
        if (biome.getRainfall() <= 0.05F && biome.getDefaultTemperature() >= 0.9F) {
            return Blocks.SANDSTONE.getDefaultState();
        }
        if (biome.getRainfall() > 0.85F && biome.getDefaultTemperature() > 0.8F) {
            return Blocks.MOSSY_COBBLESTONE.getDefaultState();
        }
        return Blocks.GRAVEL.getDefaultState();
    }

    /** 路基层（路面下面那层 / 桥墩 / 托底）。 */
    public static IBlockState base(final World world, final int x, final int z) {
        final Biome biome = biomeAt(world, x, z);

        if (biome == Biomes.SWAMPLAND || biome == Biomes.MUTATED_SWAMPLAND) {
            return Blocks.COBBLESTONE.getDefaultState();
        }
        if (biome.isSnowyBiome()) {
            return Blocks.STONEBRICK.getDefaultState();
        }
        return Blocks.STONE.getDefaultState();
    }
}
