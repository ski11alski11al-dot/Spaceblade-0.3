package dev.spaceblade.entity;

import dev.spaceblade.registry.ModEntities;
import dev.spaceblade.server.AbilityHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Остаточный образ игрока: визуально фиолетовая копия, наносит урон тем, кто в него попал. */
public class AfterimageEntity extends Entity {
    public static final int LIFE = 30;
    private static final EntityDataAccessor<Optional<UUID>> OWNER =
            SynchedEntityData.defineId(AfterimageEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    private Set<Integer> hit = new HashSet<>();
    private float damage = 15f;

    public AfterimageEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public static AfterimageEntity spawn(ServerPlayer owner, Set<Integer> sharedHit, float damage) {
        AfterimageEntity e = new AfterimageEntity(ModEntities.AFTERIMAGE.get(), owner.level());
        e.moveTo(owner.getX(), owner.getY(), owner.getZ(), owner.getYRot(), 0);
        e.entityData.set(OWNER, Optional.of(owner.getUUID()));
        e.hit = sharedHit;
        e.damage = damage;
        owner.level().addFreshEntity(e);
        return e;
    }

    public UUID getOwnerId() { return entityData.get(OWNER).orElse(null); }

    @Override
    protected void defineSynchedData() { entityData.define(OWNER, Optional.empty()); }

    @Override
    public void tick() {
        super.tick();
        if (tickCount >= LIFE) {
            if (!level().isClientSide) discard();
            return;
        }
        if (!level().isClientSide && getOwnerId() != null) {
            Entity o = ((net.minecraft.server.level.ServerLevel) level()).getEntity(getOwnerId());
            if (o instanceof ServerPlayer owner) {
                for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.5))) {
                    if (AbilityHandler.valid(e, owner) && hit.add(e.getId())) {
                        e.hurt(owner.damageSources().playerAttack(owner), damage);
                    }
                }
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
