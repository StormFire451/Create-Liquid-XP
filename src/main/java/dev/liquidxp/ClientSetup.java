package dev.liquidxp;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = LiquidXP.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class ClientSetup {
    private static final ResourceLocation STILL =
            ResourceLocation.fromNamespaceAndPath(LiquidXP.MODID, "block/liquid_xp_still");
    private static final ResourceLocation FLOW =
            ResourceLocation.fromNamespaceAndPath(LiquidXP.MODID, "block/liquid_xp_flow");

    @SubscribeEvent
    public static void onRenderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModRegistry.XP_DRAIN_PLATE_BE.get(), XpDrainPlateRenderer::new);
    }

    @SubscribeEvent
    public static void onClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override public ResourceLocation getStillTexture() { return STILL; }
            @Override public ResourceLocation getFlowingTexture() { return FLOW; }
        }, ModRegistry.LIQUID_XP_TYPE.get());
    }
}
