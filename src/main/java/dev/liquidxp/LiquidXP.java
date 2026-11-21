package dev.liquidxp;

import com.simibubi.create.api.effect.OpenPipeEffectHandler;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

@Mod(LiquidXP.MODID)
public class LiquidXP {
    public static final String MODID = "liquid_xp";

    public LiquidXP(IEventBus modBus, ModContainer container) {
        ModRegistry.register(modBus);
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        modBus.addListener(this::onCommonSetup);
        modBus.addListener(this::onCapabilities);
        modBus.addListener(this::onCreativeTab);
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        // Makes open-ended Create pipes spawn XP orbs when Liquid XP flows out of them.
        event.enqueueWork(() -> OpenPipeEffectHandler.REGISTRY.register(ModRegistry.LIQUID_XP.get(), new XpPipeEffect()));
    }

    private void onCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
                ModRegistry.XP_DRAIN_PLATE_BE.get(),
                (be, side) -> be.getFluidHandler());
    }

    private void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ModRegistry.XP_DRAIN_PLATE_ITEM.get());
        }
    }
}
