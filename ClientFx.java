package dev.spaceblade.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.spaceblade.SpaceBladeMod;
import dev.spaceblade.client.fx.Fx;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = SpaceBladeMod.MODID, value = Dist.CLIENT)
public class ClientFx {
    public static final List<Fx> LIST = new ArrayList<>();

    public static void add(Fx fx) { LIST.add(fx); }

    public static void tickAll() {
        for (Fx f : LIST) f.tick();
        LIST.removeIf(Fx::dead);
    }

    public static boolean handHidden(int entityId) {
        for (Fx f : LIST) if (f.entityId() == entityId && f.hidesHand()) return true;
        return false;
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || LIST.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        Camera cam = e.getCamera();
        Vec3 cp = cam.getPosition();
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        ps.translate(-cp.x, -cp.y, -cp.z);
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        for (Fx f : new ArrayList<>(LIST)) f.render(ps, buf, cam, e.getPartialTick());
        buf.endBatch();
        ps.popPose();
    }
}
