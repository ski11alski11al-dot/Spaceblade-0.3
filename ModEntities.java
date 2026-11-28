package dev.spaceblade.registry;

import dev.spaceblade.SpaceBladeMod;
import dev.spaceblade.entity.AfterimageEntity;
import dev.spaceblade.entity.RiftPortalEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, SpaceBladeMod.MODID);
    public static final RegistryObject<EntityType<AfterimageEntity>> AFTERIMAGE = ENTITIES.register("afterimage",
            () -> EntityType.Builder.<AfterimageEntity>of(AfterimageEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.8f).clientTrackingRange(10).updateInterval(2).noSave()
                    .build("afterimage"));
    public static final RegistryObject<EntityType<RiftPortalEntity>> RIFT_PORTAL = ENTITIES.register("rift_portal",
            () -> EntityType.Builder.<RiftPortalEntity>of(RiftPortalEntity::new, MobCategory.MISC)
                    .sized(1.4f, 2.8f).clientTrackingRange(12).updateInterval(5).noSave()
                    .build("rift_portal"));
}
