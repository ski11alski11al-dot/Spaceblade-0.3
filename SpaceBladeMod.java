package dev.spaceblade;

import dev.spaceblade.net.Net;
import dev.spaceblade.registry.ModEntities;
import dev.spaceblade.registry.ModItems;
import dev.spaceblade.registry.ModParticles;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(SpaceBladeMod.MODID)
public class SpaceBladeMod {
    public static final String MODID = "spaceblade";

    public SpaceBladeMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(bus);
        ModParticles.PARTICLES.register(bus);
        ModEntities.ENTITIES.register(bus);
        bus.addListener(this::common);
        bus.addListener(this::tab);
    }

    private void common(FMLCommonSetupEvent e) {
        e.enqueueWork(Net::init);
    }

    private void tab(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.COMBAT) e.accept(ModItems.SPACE_BLADE);
    }
}
