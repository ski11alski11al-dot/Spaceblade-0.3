package dev.spaceblade.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.spaceblade.client.fx.Fx;
import dev.spaceblade.client.fx.FxDraw;
import dev.spaceblade.client.fx.RiftDraw;
import dev.spaceblade.entity.RiftPortalEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class RiftPortalRenderer extends EntityRenderer<RiftPortalEntity> {
    public RiftPortalRenderer(EntityRendererProvider.Context c) { super(c); }

    @Override
    public ResourceLocation getTextureLocation(RiftPortalEntity e) { return FxDraw.COSMOS; }

    @Override
    public void render(RiftPortalEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        Camera cam = this.entityRenderDispatcher.camera;
        float age = e.tickCount + pt;
        float open = Fx.smooth(age / 12f) * (1f - Fx.smooth((age - (RiftPortalEntity.LIFE - 12)) / 12f));
        if (open <= 0.01f) return;
        Vec3 epos = new Vec3(Mth.lerp(pt, e.xo, e.getX()), Mth.lerp(pt, e.yo, e.getY()), Mth.lerp(pt, e.zo, e.getZ()));
        Vec3 camRel = cam.getPosition().subtract(epos);
        RiftDraw.draw(ps, buf, new Vec3(0, 1.4, 0), camRel, cam.getLeftVector(), cam.getLookVector(),
                Fx.clamp01(age / 8f), open, 1f, age, 1.15, e.getId());
    }
}
