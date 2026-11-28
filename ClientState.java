package dev.spaceblade.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

public class ClientState {
    public static final long[] END = new long[5];
    public static final int[] TOTAL = {200, 600, 300, 1200, 900};
    public static int selected = 0;
    public static long zapEnd = 0;
    /** entityId -> игровой тик, когда закончится пробуждение (с затуханием). */
    public static final Map<Integer, Long> AWAKEN = new HashMap<>();

    public static long awakenRemaining(int id) {
        Long e = AWAKEN.get(id);
        Level l = Minecraft.getInstance().level;
        if (e == null || l == null) return 0;
        long r = e - l.getGameTime();
        if (r <= 0) { AWAKEN.remove(id); return 0; }
        return r;
    }

    /** 1 = полное (меч x1.5), 0.5 = угасает (x1.25), 0 = обычный. */
    public static float awakenStage(int id) {
        long r = awakenRemaining(id);
        return r > 100 ? 1f : r > 50 ? 0.5f : 0f;
    }
}
