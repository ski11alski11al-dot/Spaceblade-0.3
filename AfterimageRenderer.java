package dev.spaceblade.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.spaceblade.entity.AfterimageEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

/** Рисует полупрозрачную фиолетовую копию игрока (со скином владельца). */
public class AfterimageRenderer extends EntityRenderer<AfterimageEntity> {
    private final PlayerModel<AbstractClientPlayer> wide, slim;

    public AfterimageRenderer(EntityRendererProvider.Context c) {
        super(c);
        wide = new PlayerModel<>(c.bakeLayer(ModelLayers.PLAYER), false);
        slim = new PlayerModel<>(c.bakeLayer(ModelLayers.PLAYER_SLIM), true);
    }

    @Override
    public ResourceLocation getTextureLocation(AfterimageEntity e) { return DefaultPlayerSkin.getDefaultSkin(); }

    @Override
    public void render(AfterimageEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        ResourceLocation skin = DefaultPlayerSkin.getDefaultSkin();
        boolean isSlim = false;
        UUID owner = e.getOwnerId();
        Player pl = owner == null ? null : e.level().getPlayerByUUID(owner);
        if (pl instanceof AbstractClientPlayer acp) {
            skin = acp.getSkinTextureLocation();
            isSlim = "slim".equals(acp.getModelName());
        }
        PlayerModel<AbstractClientPlayer> m = isSlim ? slim : wide;
        float age = (e.tickCount + pt) / AfterimageEntity.LIFE;
        float a = Math.max(0f, 0.7f * (1f - age));
        if (a <= 0.01f) return;

        // поза «рывка»: наклон вперёд, руки назад
        m.setAllVisible(true);
        m.young = false;
        m.head.xRot = 0.25f; m.head.yRot = 0; m.head.zRot = 0;
        m.body.xRot = 0.45f;
        m.rightArm.xRot = 1.1f; m.leftArm.xRot = 1.1f;
        m.rightArm.zRot = 0.15f; m.leftArm.zRot = -0.15f;
        m.rightLeg.xRot = -0.7f; m.leftLeg.xRot = 0.5f;
        m.hat.copyFrom(m.head);
        m.jacket.copyFrom(m.body);
        m.leftSleeve.copyFrom(m.leftArm);
        m.rightSleeve.copyFrom(m.rightArm);
        m.leftPants.copyFrom(m.leftLeg);
        m.rightPants.copyFrom(m.rightLeg);

        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(180f - e.getYRot()));
        ps.scale(-1f, -1f, 1f);
        ps.translate(0f, -1.501f, 0f);
        m.renderToBuffer(ps, buf.getBuffer(RenderType.entityTranslucentEmissive(skin)), 0xF000F0,
                OverlayTexture.NO_OVERLAY, 0.7f, 0.35f, 1.0f, a);
        ps.popPose();
    }
}
