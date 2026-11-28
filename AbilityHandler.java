package dev.spaceblade.server;

import dev.spaceblade.SpaceBladeMod;
import dev.spaceblade.entity.AfterimageEntity;
import dev.spaceblade.entity.RiftPortalEntity;
import dev.spaceblade.net.AwakenPacket;
import dev.spaceblade.net.CooldownPacket;
import dev.spaceblade.net.FxPacket;
import dev.spaceblade.net.Net;
import dev.spaceblade.registry.ModEntities;
import dev.spaceblade.registry.ModItems;
import dev.spaceblade.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.*;

@Mod.EventBusSubscriber(modid = SpaceBladeMod.MODID)
public class AbilityHandler {
    public static final int COUNT = 5;
    // 0 взмах, 1 луч, 2 рывок, 3 пробуждение, 4 портал
    public static final int[] COOLDOWN = {200, 600, 300, 1200, 900};   // тики: 10 с / 30 с / 15 с / 60 с / 45 с
    public static final float[] DAMAGE = {10f, 25f, 15f, 0f, 0f};
    public static final float PASSIVE_DAMAGE = 3f;
    public static final int PASSIVE_PERIOD = 200;

    public static final int AWAKEN_TICKS = 400;      // 20 с усилений
    public static final int AWAKEN_VISUAL = 500;     // + 5 с плавного угасания
    public static final float AWAKEN_ABILITY_BONUS = 3f;
    public static final float AWAKEN_MELEE_BONUS = 4f;
    public static final int AWAKEN_CD_DIVISOR = 3;
    private static final UUID MELEE_MOD = UUID.fromString("5b2d7a10-3f5e-4c1a-9a53-0d6f1e7c2b11");

    private interface Task { boolean tick(); }

    private static final Map<UUID, Boolean> HELD = new HashMap<>();
    private static final Map<UUID, long[]> READY = new HashMap<>();
    private static final Map<UUID, Integer> SELECTED = new HashMap<>();
    private static final Map<UUID, Long> AWAKE_END = new HashMap<>();
    private static final Map<UUID, Long> AWAKE_VISUAL_END = new HashMap<>();
    private static final List<Task> TASKS = new ArrayList<>();
    private static final List<Task> NEW_TASKS = new ArrayList<>();

    // ---------------------------------------------------------------- события

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) HELD.put(p.getUUID(), isHolding(p));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        UUID id = e.getEntity().getUUID();
        HELD.remove(id); READY.remove(id); SELECTED.remove(id); AWAKE_END.remove(id); AWAKE_VISUAL_END.remove(id);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        TASKS.addAll(NEW_TASKS);
        NEW_TASKS.clear();
        TASKS.removeIf(Task::tick);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.level().isClientSide) return;
        if (!(e.player instanceof ServerPlayer p)) return;

        boolean now = isHolding(p);
        Boolean prev = HELD.put(p.getUUID(), now);
        if (prev != null && prev != now) {
            // молния в руке: клинок «собирается» из разряда / распадается в него (себе показывает клиент сам)
            Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> p), FxPacket.draw(p.getId(), !now));
            p.serverLevel().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 0.5f, 1.9f);
            p.serverLevel().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.8f, 1.5f);
        }

        // +4 урона меча на время пробуждения
        boolean awake = isAwake(p);
        AttributeInstance atk = p.getAttribute(Attributes.ATTACK_DAMAGE);
        if (atk != null) {
            boolean want = now && awake;
            AttributeModifier cur = atk.getModifier(MELEE_MOD);
            if (want && cur == null) {
                atk.addTransientModifier(new AttributeModifier(MELEE_MOD, "spaceblade_awaken", AWAKEN_MELEE_BONUS, AttributeModifier.Operation.ADDITION));
            } else if (!want && cur != null) {
                atk.removeModifier(MELEE_MOD);
            }
        }
        Long vis = AWAKE_VISUAL_END.get(p.getUUID());
        if (vis != null && p.serverLevel().getGameTime() >= vis) { AWAKE_VISUAL_END.remove(p.getUUID()); AWAKE_END.remove(p.getUUID()); }

        int period = awake ? PASSIVE_PERIOD / AWAKEN_CD_DIVISOR : PASSIVE_PERIOD;
        if (now && p.tickCount % period == 0 && p.isAlive()) passive(p, PASSIVE_DAMAGE + (awake ? AWAKEN_ABILITY_BONUS : 0));
    }

    // ---------------------------------------------------------------- общее

    public static boolean isHolding(Player p) {
        return p.getMainHandItem().is(ModItems.SPACE_BLADE.get());
    }

    public static boolean isAwake(Player p) {
        Long end = AWAKE_END.get(p.getUUID());
        return end != null && p.level().getGameTime() < end;
    }

    public static boolean valid(LivingEntity e, Player owner) {
        if (e == owner || !e.isAlive() || e instanceof ArmorStand) return false;
        if (e instanceof TamableAnimal t && t.isOwnedBy(owner)) return false;
        if (e instanceof Player o && !owner.canHarmPlayer(o)) return false;
        return !e.isAlliedTo(owner);
    }

    private static void sendNear(ServerLevel l, Vec3 near, Object pkt) {
        Net.CHANNEL.send(PacketDistributor.NEAR.with(() ->
                new PacketDistributor.TargetPoint(near.x, near.y, near.z, 80, l.dimension())), pkt);
    }

    private static void burst(ServerLevel l, ParticleOptions t, Vec3 p, int n, double spread, double speed) {
        l.sendParticles(t, p.x, p.y, p.z, n, spread, spread, spread, speed);
    }

    private static void hurt(ServerPlayer p, LivingEntity e, float dmg) {
        e.hurt(p.damageSources().playerAttack(p), dmg);
    }

    private static Vec3 handPos(ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : right.normalize();
        return p.getEyePosition().add(look.scale(0.9)).add(right.scale(0.35)).add(0, -0.3, 0);
    }

    private static double distSeg(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double t = Mth.clamp(p.subtract(a).dot(ab) / ab.lengthSqr(), 0, 1);
        return p.distanceTo(a.add(ab.scale(t)));
    }

    private static void sound(ServerLevel l, Vec3 p, SoundEvent s, float vol, float pitch) {
        l.playSound(null, p.x, p.y, p.z, s, SoundSource.PLAYERS, vol, pitch);
    }

    // ---------------------------------------------------------------- выбор и использование

    public static void select(ServerPlayer p, int slot) {
        if (slot >= 0 && slot < COUNT) SELECTED.put(p.getUUID(), slot);
    }

    public static void useSelected(ServerPlayer p) {
        use(p, SELECTED.getOrDefault(p.getUUID(), 0));
    }

    public static void use(ServerPlayer p, int slot) {
        if (slot < 0 || slot >= COUNT || !isHolding(p) || !p.isAlive()) return;
        ServerLevel l = p.serverLevel();
        long now = l.getGameTime();
        long[] ready = READY.computeIfAbsent(p.getUUID(), k -> new long[COUNT]);
        if (now < ready[slot]) {
            float sec = (ready[slot] - now) / 20f;
            p.displayClientMessage(Component.translatable("message.spaceblade.cooldown", String.format("%.1f", sec)), true);
            return;
        }
        boolean awake = isAwake(p);
        if (slot == 3 && awake) return; // уже пробуждён
        int cd = COOLDOWN[slot];
        if (awake && slot != 3) cd = Math.max(20, cd / AWAKEN_CD_DIVISOR);
        ready[slot] = now + cd;
        Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new CooldownPacket(slot, cd));
        p.swing(InteractionHand.MAIN_HAND, true);
        float bonus = awake ? AWAKEN_ABILITY_BONUS : 0f;
        switch (slot) {
            case 0 -> slash(p, DAMAGE[0] + bonus, awake);
            case 1 -> beam(p, DAMAGE[1] + bonus, awake);
            case 2 -> dash(p, DAMAGE[2] + bonus);
            case 3 -> awaken(p);
            default -> portal(p);
        }
    }

    // ---------------------------------------------------------------- 1: взмах + электрическая волна

    private static void slash(ServerPlayer p, float dmg, boolean big) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 origin = p.position().add(0, p.getBbHeight() * 0.62, 0);
        Vec3 dir = new Vec3(look.x, look.y * 0.3, look.z).normalize();
        Vec3 right = dir.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : right.normalize();
        final Vec3 fRight = right;
        sendNear(l, origin, FxPacket.slash(origin, look));
        sound(l, origin, SoundEvents.PLAYER_ATTACK_SWEEP, 1.2f, 0.7f);
        sound(l, origin, SoundEvents.TRIDENT_THUNDER, 0.6f, 1.6f);

        Set<Integer> hit = new HashSet<>();
        int[] t = {0};
        double width = big ? 2.6 : 1.9;
        NEW_TASKS.add(() -> {
            double dist = 1.3 + t[0] * 0.9;
            Vec3 c = origin.add(dir.scale(dist));
            sendNear(l, c, FxPacket.arc(c.subtract(fRight.scale(width)), c.add(fRight.scale(width)), 4));
            burst(l, ModParticles.ELECTRIC.get(), c, big ? 12 : 6, 0.9, 0.05);
            burst(l, ModParticles.VOID_SPARK.get(), c, big ? 4 : 2, 0.6, 0.03);
            AABB box = new AABB(c, c).inflate(width - 0.1, 1.4, width - 0.1);
            for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, box, x -> valid(x, p))) {
                if (hit.add(e.getId())) {
                    hurt(p, e, dmg);
                    Vec3 ec = e.getBoundingBox().getCenter();
                    sendNear(l, ec, FxPacket.arc(c, ec, 6));
                    burst(l, ModParticles.ELECTRIC.get(), ec, 14, 0.4, 0.15);
                }
            }
            return ++t[0] >= (big ? 10 : 8);
        });
    }

    // ---------------------------------------------------------------- 2: космический плазменный луч

    private static void beam(ServerPlayer p, float dmg, boolean big) {
        ServerLevel l = p.serverLevel();
        sound(l, p.position(), SoundEvents.BEACON_ACTIVATE, 1.0f, 1.6f);
        int[] t = {0};
        final int CHARGE = 12;
        NEW_TASKS.add(() -> {
            if (!p.isAlive()) return true;
            Vec3 hand = handPos(p);
            if (t[0] < CHARGE) {
                for (int i = 0; i < 4; i++) {
                    double r = 2.2 * (1.0 - t[0] / (double) CHARGE) + 0.3;
                    Vec3 o = new Vec3(l.random.nextGaussian(), l.random.nextGaussian(), l.random.nextGaussian()).normalize().scale(r);
                    Vec3 pos = hand.add(o);
                    Vec3 vel = hand.subtract(pos).scale(0.22);
                    l.sendParticles(ModParticles.PLASMA.get(), pos.x, pos.y, pos.z, 0, vel.x, vel.y, vel.z, 1.0);
                }
                burst(l, ModParticles.VOID_SPARK.get(), hand, 1, 0.15, 0.02);
                t[0]++;
                return false;
            }
            Vec3 start = hand;
            Vec3 dir = p.getLookAngle();
            Vec3 end = start.add(dir.scale(32));
            var clip = l.clip(new ClipContext(p.getEyePosition(), p.getEyePosition().add(dir.scale(32)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (clip.getType() != HitResult.Type.MISS) end = clip.getLocation();
            final Vec3 fEnd = end;
            sendNear(l, start, FxPacket.beam(start, fEnd));
            sound(l, start, SoundEvents.WARDEN_SONIC_BOOM, 1.2f, 1.5f);
            sound(l, start, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.5f, 1.8f);

            double radius = big ? 1.8 : 1.3;
            AABB box = new AABB(start, fEnd).inflate(radius + 0.2);
            for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, box, x -> valid(x, p))) {
                if (distSeg(e.getBoundingBox().getCenter(), start, fEnd) <= radius) {
                    hurt(p, e, dmg);
                    burst(l, ModParticles.PLASMA.get(), e.getBoundingBox().getCenter(), 10, 0.4, 0.12);
                }
            }
            double len = start.distanceTo(fEnd);
            for (double d = 0; d < len; d += big ? 0.8 : 1.2) {
                burst(l, ModParticles.VOID_SPARK.get(), start.add(fEnd.subtract(start).normalize().scale(d)), 2, 0.25, 0.04);
            }
            burst(l, ModParticles.PLASMA.get(), fEnd, big ? 36 : 20, 0.6, 0.2);
            burst(l, ModParticles.ELECTRIC.get(), fEnd, big ? 36 : 20, 0.8, 0.3);
            return true;
        });
    }

    // ---------------------------------------------------------------- 3: рывок с остаточными образами

    private static void dash(ServerPlayer p, float dmg) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 dir = new Vec3(look.x, Mth.clamp(look.y * 0.3, -0.15, 0.25), look.z).normalize();
        Set<Integer> hit = new HashSet<>();
        sound(l, p.position(), SoundEvents.ENDERMAN_TELEPORT, 1.2f, 0.6f);
        sound(l, p.position(), SoundEvents.TRIDENT_RIPTIDE_3, 0.8f, 1.4f);
        int[] t = {0};
        NEW_TASKS.add(() -> {
            if (!p.isAlive()) return true;
            p.setDeltaMovement(dir.scale(1.5));
            p.hurtMarked = true;
            p.fallDistance = 0;
            if (t[0] % 2 == 0) AfterimageEntity.spawn(p, hit, dmg);
            Vec3 c = p.position().add(0, 1, 0);
            burst(l, ModParticles.VOID_SPARK.get(), c, 5, 0.4, 0.05);
            burst(l, ModParticles.ELECTRIC.get(), c, 4, 0.5, 0.1);
            for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(0.9), x -> valid(x, p))) {
                if (hit.add(e.getId())) {
                    hurt(p, e, dmg);
                    burst(l, ModParticles.PLASMA.get(), e.getBoundingBox().getCenter(), 8, 0.4, 0.1);
                }
            }
            return ++t[0] >= 8;
        });
    }

    // ---------------------------------------------------------------- 4: пробуждение клинка (20 с усилений)

    private static void awaken(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        sendNear(l, p.position(), FxPacket.awakenRift(p.getId()));
        sound(l, p.position(), SoundEvents.GLASS_BREAK, 1.0f, 0.5f);
        sound(l, p.position(), SoundEvents.ENDERMAN_TELEPORT, 1.2f, 0.4f);
        int[] t = {0};
        NEW_TASKS.add(() -> {
            if (!p.isAlive()) return true;
            if (t[0] == 24) {
                sound(l, p.position(), SoundEvents.WARDEN_SONIC_BOOM, 0.9f, 0.6f);
                sound(l, p.position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8f, 1.2f);
            }
            if (t[0] == 44) {
                long now = l.getGameTime();
                AWAKE_END.put(p.getUUID(), now + AWAKEN_TICKS);
                AWAKE_VISUAL_END.put(p.getUUID(), now + AWAKEN_VISUAL);
                sendNear(l, p.position(), new AwakenPacket(p.getId(), AWAKEN_VISUAL));
                Vec3 hand = handPos(p);
                burst(l, ModParticles.PLASMA.get(), hand, 30, 0.8, 0.25);
                burst(l, ModParticles.ELECTRIC.get(), hand, 40, 1.0, 0.4);
                sound(l, p.position(), SoundEvents.BEACON_POWER_SELECT, 1.0f, 1.2f);
                return true;
            }
            t[0]++;
            return false;
        });
    }

    // ---------------------------------------------------------------- 5: портал-разлом (телепорт в пределах 100 блоков)

    private static void portal(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 pos = p.position().add(flat.scale(2.3));
        RiftPortalEntity e = new RiftPortalEntity(ModEntities.RIFT_PORTAL.get(), l);
        e.setOwner(p.getUUID());
        e.setPos(pos.x, pos.y, pos.z);
        l.addFreshEntity(e);
        sound(l, pos, SoundEvents.GLASS_BREAK, 1.0f, 0.5f);
        sound(l, pos, SoundEvents.PORTAL_TRIGGER, 0.4f, 1.6f);
    }

    /** Вызывается порталом, когда владелец вошёл. true = телепорт удался. */
    public static boolean portalTeleport(ServerPlayer p, RiftPortalEntity portal) {
        ServerLevel l = p.serverLevel();
        for (int attempt = 0; attempt < 14; attempt++) {
            int dx = l.random.nextInt(201) - 100;
            int dz = l.random.nextInt(201) - 100;
            if (Math.abs(dx) + Math.abs(dz) < 12) continue;
            int x = Mth.floor(p.getX()) + dx;
            int z = Mth.floor(p.getZ()) + dz;
            l.getChunk(x >> 4, z >> 4);
            int y = findSafeY(l, x, z, Mth.floor(p.getY()));
            if (y == Integer.MIN_VALUE) continue;
            if (!l.getWorldBorder().isWithinBounds(new BlockPos(x, y, z))) continue;

            Vec3 from = p.position().add(0, 1.3, 0);
            sendNear(l, from, FxPacket.riftAt(from, 24, 1.0));
            sound(l, p.position(), SoundEvents.ENDERMAN_TELEPORT, 1.2f, 0.5f);
            burst(l, ModParticles.VOID_SPARK.get(), from, 30, 0.6, 0.1);

            p.teleportTo(l, x + 0.5, y, z + 0.5, p.getYRot(), p.getXRot());
            p.fallDistance = 0;
            p.setDeltaMovement(Vec3.ZERO);
            p.hurtMarked = true;

            Vec3 to = new Vec3(x + 0.5, y + 1.3, z + 0.5);
            sendNear(l, to, FxPacket.riftAt(to, 30, 1.0));
            sound(l, to, SoundEvents.ENDERMAN_TELEPORT, 1.2f, 0.7f);
            sound(l, to, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.4f, 1.9f);
            burst(l, ModParticles.ELECTRIC.get(), to, 40, 0.8, 0.3);
            burst(l, ModParticles.PLASMA.get(), to, 12, 0.6, 0.1);

            p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));       // головокружение
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 1));     // регенерация II на 3 с
            Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), FxPacket.screenZap()); // молнии на экране
            return true;
        }
        p.displayClientMessage(Component.translatable("message.spaceblade.nosafe"), true);
        return false;
    }

    private static boolean passable(ServerLevel l, BlockPos pos) {
        return l.getBlockState(pos).getCollisionShape(l, pos).isEmpty() && l.getFluidState(pos).isEmpty();
    }

    private static int findSafeY(ServerLevel l, int x, int z, int refY) {
        int min = l.getMinBuildHeight() + 2;
        if (l.dimensionType().hasCeiling()) {
            int start = Math.min(refY + 16, l.dimensionType().logicalHeight() - 3);
            for (int y = start; y > min; y--) {
                BlockPos feet = new BlockPos(x, y, z);
                BlockPos floor = feet.below();
                if (!l.getBlockState(floor).getCollisionShape(l, floor).isEmpty()
                        && !l.getFluidState(floor).is(FluidTags.LAVA)
                        && passable(l, feet) && passable(l, feet.above())) return y;
            }
            return Integer.MIN_VALUE;
        }
        int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y <= min) return Integer.MIN_VALUE;
        BlockPos floor = new BlockPos(x, y - 1, z);
        if (l.getFluidState(floor).is(FluidTags.LAVA)) return Integer.MIN_VALUE;
        BlockPos feet = new BlockPos(x, y, z);
        if (!passable(l, feet) || !passable(l, feet.above())) return Integer.MIN_VALUE;
        return y;
    }

    // ---------------------------------------------------------------- пассивка: электричество из спины

    private static void passive(ServerPlayer p, float dmg) {
        ServerLevel l = p.serverLevel();
        List<LivingEntity> list = new ArrayList<>(l.getEntitiesOfClass(LivingEntity.class,
                p.getBoundingBox().inflate(7), e -> valid(e, p) && e.distanceToSqr(p) <= 49));
        if (list.isEmpty()) return;
        list.sort(Comparator.comparingDouble(e -> e.distanceToSqr(p)));
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 back = p.position().add(0, p.getBbHeight() * 0.7, 0).subtract(flat.scale(0.35));
        sound(l, back, SoundEvents.TRIDENT_THUNDER, 0.5f, 1.9f);
        for (int i = 0; i < Math.min(6, list.size()); i++) {
            LivingEntity e = list.get(i);
            hurt(p, e, dmg);
            Vec3 ec = e.getBoundingBox().getCenter();
            sendNear(l, back, FxPacket.arc(back, ec, 8));
            burst(l, ModParticles.ELECTRIC.get(), ec, 10, 0.3, 0.12);
        }
        burst(l, ModParticles.ELECTRIC.get(), back, 8, 0.3, 0.1);
    }
}
