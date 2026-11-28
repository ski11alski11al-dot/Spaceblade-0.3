package dev.spaceblade.registry;

import dev.spaceblade.SpaceBladeMod;
import dev.spaceblade.item.SpaceBladeItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, SpaceBladeMod.MODID);
    public static final RegistryObject<Item> SPACE_BLADE = ITEMS.register("space_blade", SpaceBladeItem::new);
}
