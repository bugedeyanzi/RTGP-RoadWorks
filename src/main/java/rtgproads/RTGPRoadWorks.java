package rtgproads;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;

import rtgproads.world.RoadWorldGenerator;

/**
 * RTGP-RoadWorks（RTGP-路工）—— 为 RTGP-SkyRailway 的世界生成道路网络。
 *
 * <p>路网用的是 {@code (世界种子 ^ 每存档随机盐, 坐标)} 的纯函数：
 * <ul>
 *   <li>每张新存档随机生成一份 salt（存在该存档的 WorldSavedData 里），
 *       所以<b>种子相同、存档不同，路也不同</b>；</li>
 *   <li>同一张存档里 salt 不变，所以路网稳定、不会随区块加载顺序变化；</li>
 *   <li>不保存路网数据，只保存 8 字节的 salt，每次按需重新算。</li>
 * </ul>
 */
@Mod(
    modid = RTGPRoadWorks.MOD_ID,
    name = RTGPRoadWorks.MOD_NAME,
    version = RTGPRoadWorks.VERSION,
    dependencies = "required-after:rtg@[9.1.0-0.5.3,);required-after:cavebiomesapi;",
    acceptableRemoteVersions = "*"
)
public final class RTGPRoadWorks {

    public static final String MOD_ID = "rtgproads";
    public static final String MOD_NAME = "RTGP-RoadWorks";
    public static final String VERSION = "0.1.0";

    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    @Mod.EventHandler
    public void preInit(final FMLPreInitializationEvent event) {
        RoadConfig.load(event.getSuggestedConfigurationFile());
    }

    @Mod.EventHandler
    public void init(final FMLInitializationEvent event) {
        // weight 100：尽量排在其它 IWorldGenerator 之后。
        // RTGP-SkyRailway 的 LatePopulatingChunk.populate 先跑 RTG 自己的 decorate，
        // 再调 GameRegistry.generateWorld，所以本 mod 的 generate 在 RTG 装饰之后。
        GameRegistry.registerWorldGenerator(new RoadWorldGenerator(), 100);
    }
}
