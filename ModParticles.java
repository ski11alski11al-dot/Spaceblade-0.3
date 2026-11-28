package dev.spaceblade.registry;

import dev.spaceblade.SpaceBladeMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, SpaceBladeMod.MODID);
    public static final RegistryObject<SimpleParticleType> VOID_SPARK = PARTICLES.register("void_spark", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> PLASMA = PARTICLES.register("plasma", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> ELECTRIC = PARTICLES.register("electric", () -> new SimpleParticleType(false));
}
