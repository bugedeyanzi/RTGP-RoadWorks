package rtgproads.world;

/**
 * 一条路段：二次贝塞尔曲线（起点 P0、控制点 C、终点 P1）。
 *
 * <p>端点与控制点完全由路网种子推导，所以同一张存档里
 * 任何时刻、任何区块加载顺序算出来的路段都一样。
 */
public final class RoadEdge {

    public final long key;
    public final double x0;
    public final double z0;
    public final double x1;
    public final double z1;
    public final double cx;
    public final double cz;
    /** 村庄支线（true）还是主干道（false）。 */
    public final boolean spur;

    public RoadEdge(final long key, final double x0, final double z0,
                    final double x1, final double z1,
                    final double cx, final double cz, final boolean spur) {
        this.key = key;
        this.x0 = x0;
        this.z0 = z0;
        this.x1 = x1;
        this.z1 = z1;
        this.cx = cx;
        this.cz = cz;
        this.spur = spur;
    }

    /** 起终点直线距离（用来决定纵断面采样点数）。 */
    public double length() {
        final double dx = x1 - x0;
        final double dz = z1 - z0;
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** 曲线上 t 处的坐标，写进 out[0]、out[1]。 */
    public void point(final double t, final double[] out) {
        final double u = 1.0D - t;
        out[0] = u * u * x0 + 2.0D * u * t * cx + t * t * x1;
        out[1] = u * u * z0 + 2.0D * u * t * cz + t * t * z1;
    }

    /**
     * 粗筛：贝塞尔曲线落在三个控制点（P0、C、P1）的凸包内，
     * 用三个点的包围盒判断这条边有没有可能碰到这个区块。
     */
    public boolean intersectsChunk(final int chunkX, final int chunkZ) {
        final double loX = Math.min(x0, Math.min(x1, cx));
        final double hiX = Math.max(x0, Math.max(x1, cx));
        final double loZ = Math.min(z0, Math.min(z1, cz));
        final double hiZ = Math.max(z0, Math.max(z1, cz));
        final double bx = chunkX * 16.0D;
        final double bz = chunkZ * 16.0D;
        return hiX >= bx && loX <= bx + 16.0D
            && hiZ >= bz && loZ <= bz + 16.0D;
    }
}
