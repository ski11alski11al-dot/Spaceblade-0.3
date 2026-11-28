package dev.spaceblade.entity;

import dev.spaceblade.registry.ModParticles;
import dev.spaceblade.server.AbilityHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

import java.util.UUID;

/** Разлом-портал: владелец заходит в него и выходит в случайной точке в пределах 100 блоков. */
public class RiftPortalEntity extends Entity {
    public static final int LIFE = 240;
    private UUID owner;

    public RiftPortalEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public void setOwner(UUID owner) { this.owner = owner; }

    @Override protected void defineSynchedData() { }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (tickCount % 2 == 0 && tickCount < LIFE - 12) {
                double x = getX() + (random.nextDouble() - 0.5) * 0.9;
                double y = getY() + 0.2 + random.nextDouble() * 2.4;
                double z = getZ() + (random.nextDouble() - 0.5) * 0.9;
                level().addParticle(ModParticles.VOID_SPARK.get(), x, y, z,
                        (random.nextDouble() - 0.5) * 0.03, 0.01, (random.nextDouble() - 0.5) * 0.03);
            }
            return;
        }
        if (tickCount >= LIFE) { discard(); return; }
        if (tickCount > 12 && owner != null) {
            Player pl = level().getPlayerByUUID(owner);
            if (pl instanceof ServerPlayer sp && sp.isAlive() && sp.getBoundingBox().intersects(getBoundingBox())) {
                if (AbilityHandler.portalTeleport(sp, this)) discard();
            }
        }
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override protected void readAdditionalSaveData(CompoundTag tag) { }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
