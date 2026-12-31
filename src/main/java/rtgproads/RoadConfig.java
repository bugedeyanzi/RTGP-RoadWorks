package rtgproads;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

/**
 * RTGP-RoadWorks 的配置（config/rtgproads.cfg）。
 *
 * <p>改动只影响<b>新生成的区块</b>，已生成的路不会重铺。
 */
public final class RoadConfig {

    private static final String CATEGORY = "roads";

    private static Configuration config;

    private static boolean enabled;
    private static int spacing;
    private static double jitter;
    private static double meander;
    private static double prune;
    private static int width;
    private static double maxSlope;
    private static int maxCut;
    private static int maxFill;
    private static int maxTunnel;
    private static int maxRelief;
    private static boolean villageSpurs;
    private static int spurMaxLength;
    private static int bridgePillarSpacing;

    private RoadConfig() {
    }

    public static void load(final File file) {
        config = new Configuration(file);
        config.load();

        enabled = config.get(CATEGORY, "enabled", true,
            "Enable the RTGP-RoadWorks road network. Only applies to newly generated chunks.").getBoolean(true);
        spacing = config.get(CATEGORY, "spacing", 256,
            "Average distance between two road nodes, in blocks.", 64, 1024).getInt(256);
        jitter = config.get(CATEGORY, "jitter", 0.32D).getDouble(0.32D);
        meander = config.get(CATEGORY, "meander", 0.30D).getDouble(0.30D);
        prune = config.get(CATEGORY, "prune", 0.25D).getDouble(0.25D);
        width = config.get(CATEGORY, "width", 3).getInt(3);
        maxSlope = config.get(CATEGORY, "maxSlope", 0.50D).getDouble(0.50D);
        maxCut = config.get(CATEGORY, "maxCut", 10).getInt(10);
        maxFill = config.get(CATEGORY, "maxFill", 6).getInt(6);
        maxTunnel = config.get(CATEGORY, "maxTunnel", 20).getInt(20);
        maxRelief = config.get(CATEGORY, "maxRelief", 0,
            "Kill a whole road segment if the terrain relief along its corridor (highest minus lowest) exceeds this many blocks. 0 = off.").getInt(0);
        villageSpurs = config.get(CATEGORY, "villageSpurs", true).getBoolean(true);
        spurMaxLength = config.get(CATEGORY, "spurMaxLength", 384).getInt(384);
        bridgePillarSpacing = config.get(CATEGORY, "bridgePillarSpacing", 8).getInt(8);

        if (config.hasChanged()) {
            config.save();
        }
    }

    public static boolean enabled() { return enabled; }
    public static int spacing() { return spacing; }
    public static double jitter() { return jitter; }
    public static double meander() { return meander; }
    public static double prune() { return prune; }
    public static int width() { return Math.max(1, width | 1); }
    public static double maxSlope() { return maxSlope; }
    public static int maxCut() { return maxCut; }
    public static int maxFill() { return maxFill; }
    public static int maxTunnel() { return maxTunnel; }
    public static int maxRelief() { return maxRelief; }
    public static boolean villageSpurs() { return villageSpurs; }
    public static int spurMaxLength() { return spurMaxLength; }
    public static int bridgePillarSpacing() { return bridgePillarSpacing; }
}
