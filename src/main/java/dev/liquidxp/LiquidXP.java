package dev.liquidxp;

import com.simibubi.create.api.effect.OpenPipeEffectHandler;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.fluids.RegisterCauldronFluidContentEvent;

@Mod(LiquidXP.MODID)
public class LiquidXP {
    public static final String MODID = "liquid_xp";

    /** Amendments (and the Supplementaries/Moonlight it needs) present: XP goes into Amendments' liquid cauldron. */
    public static final boolean AMENDMENTS = ModList.get().isLoaded("amendments") && ModList.get().isLoaded("moonlight");

    public LiquidXP(IEventBus modBus, ModContainer container) {
        ModRegistry.register(modBus);
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        modBus.addListener(this::onCommonSetup);
        modBus.addListener(this::onCapabilities);
        modBus.addListener(this::onCreativeTab);
        modBus.addListener(this::onCauldronContent);
        SelfTest.register();
        // Optional integration: the compat class (and Supplementaries/Moonlight classes) are only touched if present.
        if (ModList.get().isLoaded("supplementaries")) {
            dev.liquidxp.compat.SupplementariesCompat.init();
        }
        if (AMENDMENTS) {
            dev.liquidxp.compat.AmendmentsCompat.init();
            // Registered before Amendments' own handler (Moonlight's wrapper), so pipes get exact mB.
            modBus.addListener(net.neoforged.bus.api.EventPriority.HIGH, dev.liquidxp.compat.AmendmentsCompat::registerCapabilities);
        }
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            // Makes open-ended Create pipes spawn XP orbs when Liquid XP flows out of them.
            OpenPipeEffectHandler.REGISTRY.register(ModRegistry.LIQUID_XP.get(), new XpPipeEffect());
            XpCauldronBlock.registerInteractions();
        });
    }

    /** XP cauldron becomes a real NeoForge fluid container: 1000 mB over 4 levels = 250 mB steps. */
    private void onCauldronContent(RegisterCauldronFluidContentEvent event) {
        event.register(ModRegistry.XP_CAULDRON.get(), ModRegistry.LIQUID_XP.get(), XpValues.CAULDRON_MB, XpCauldronBlock.LEVEL);
        // With Amendments, an empty cauldron takes XP through AmendmentsCompat.emptyCauldronHandler instead (registered first).
    }

    private void onCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
                ModRegistry.XP_DRAIN_PLATE_BE.get(),
                (be, side) -> be.getFluidHandler());
        if (ModList.get().isLoaded("supplementaries")) dev.liquidxp.compat.SupplementariesCompat.registerCapabilities(event);
    }

    private void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ModRegistry.XP_DRAIN_PLATE_ITEM.get());
        }
    }
}
