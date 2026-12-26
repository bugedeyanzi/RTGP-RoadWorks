package rtgproads.world;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;

/**
 * 每张存档一份的随机盐（存在该存档的 data/rtgproads_roads.dat）。
 *
 * <p>为什么要盐：只用世界种子当路网种子的话，两张相同种子的存档会生成一模一样的路。
 * 盐在存档第一次生成路网时随机出来并写进存档，之后不再改变：
 * <ul>
 *   <li><b>同一张存档</b>：盐固定 → 路网稳定、可复现；</li>
 *   <li><b>不同存档</b>：哪怕世界种子一样 → 盐不同 → 路网不同；</li>
 *   <li>不存整张路网，只存 8 字节的 salt，路网每次按需重算。</li>
 * </ul>
 *
 * <p>存在 per-world storage（存档目录下的 data/），不是全局 map storage。
 */
public final class RoadSalt extends WorldSavedData {

    private static final String DATA_NAME = "rtgproads_roads";
    private static final String TAG_SALT = "Salt";

    private long salt;
    private boolean initialized;

    public RoadSalt(final String name) {
        super(name);
    }

    @Override
    public void readFromNBT(final NBTTagCompound nbt) {
        if (nbt.hasKey(TAG_SALT)) {
            this.salt = nbt.getLong(TAG_SALT);
            this.initialized = this.salt != 0L;
        } else {
            this.salt = 0L;
            this.initialized = false;
        }
    }

    @Override
    public NBTTagCompound writeToNBT(final NBTTagCompound compound) {
        compound.setLong(TAG_SALT, this.salt);
        return compound;
    }

    private void ensureSalt() {
        if (!this.initialized || this.salt == 0L) {
            long s;
            do {
                final UUID u = UUID.randomUUID();
                s = u.getMostSignificantBits() ^ u.getLeastSignificantBits();
            } while (s == 0L);
            this.salt = s;
            this.initialized = true;
            this.markDirty();
        }
    }

    public long salt() {
        ensureSalt();
        return this.salt;
    }

    /** 取该存档的路网盐（没有就随机生成一份并写进存档）。 */
    public static long saltOf(final World world) {
        final MapStorage storage = world.getPerWorldStorage();
        RoadSalt data = (RoadSalt) storage.getOrLoadData(RoadSalt.class, DATA_NAME);
        if (data == null) {
            data = new RoadSalt(DATA_NAME);
            storage.setData(DATA_NAME, data);
        }
        return data.salt();
    }

    /** 路网种子 = 世界种子 ^ 存档盐。 */
    public static long roadSeed(final World world) {
        return world.getSeed() ^ saltOf(world);
    }
}
