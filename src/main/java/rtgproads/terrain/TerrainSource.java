package rtgproads.terrain;

import net.minecraft.world.World;

/**
 * 地形源：RoadWorks 只通过它问「这里的数学地形高度是多少」「最高能建多高」。
 *
 * <p>目前唯一的实现是 {@link RtgpTerrain}（RTGP-SkyRailway 的 {@code getLandscape}）。
 * RTGP-ChinaTerrain 是 RTGP 的扩展群系（同一个世界类型、同一个 {@code ChunkGeneratorRTG}），
 * 地形高度一样走 {@code getLandscape}，所以也由 {@link RtgpTerrain} 覆盖，不需要单独适配。
 *
 * <p>不认识的世界拿不到 {@code TerrainSource}（null）→ 不铺路。
 */
public interface TerrainSource {

    /** (x, z) 处的数学地表高度（纯函数，不读世界里的方块）。 */
    float heightAt(World world, int x, int z);

    /** 这个世界允许的建筑高度上限（写方块用）。 */
    int maxY(World world);

    /** 这个世界要不要铺村庄支线。 */
    boolean villageSpurs(World world);

    /** 村庄网格间距（区块）。 */
    int villageDistance();
}
