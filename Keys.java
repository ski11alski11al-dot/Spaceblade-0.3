package dev.spaceblade.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public class Keys {
    public static final String CAT = "key.categories.spaceblade";
    public static final KeyMapping WHEEL = new KeyMapping("key.spaceblade.wheel", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CAT);
    /** Быстрые клавиши для первых трёх способностей (необязательны: основной способ — колесо R + ПКМ). */
    public static final KeyMapping[] SKILL = {
            new KeyMapping("key.spaceblade.skill1", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, CAT),
            new KeyMapping("key.spaceblade.skill2", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, CAT),
            new KeyMapping("key.spaceblade.skill3", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, CAT)
    };
}
