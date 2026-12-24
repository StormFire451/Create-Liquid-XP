package dev.liquidxp;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import org.joml.Matrix4f;

/** Draws the Liquid XP inside the drain plate: a glowing surface that rises with the tank, under the grate. */
public class XpDrainPlateRenderer implements BlockEntityRenderer<XpDrainPlateBlockEntity> {
    private static final ResourceLocation STILL = ResourceLocation.fromNamespaceAndPath(LiquidXP.MODID, "block/liquid_xp_still");
    private static final float MIN = 1.01f / 16f, MAX = 14.99f / 16f;
    private static final float FLOOR = 1f / 16f, TOP = 11.8f / 16f;

    public XpDrainPlateRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(XpDrainPlateBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float target = be.getFill();
        if (be.renderFill < 0) be.renderFill = target;
        else be.renderFill += (target - be.renderFill) * 0.08f; // ease toward the synced level
        float fill = be.renderFill;
        if (fill < 0.003f) return;

        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(STILL);
        VertexConsumer vc = buffers.getBuffer(RenderType.translucent());
        Matrix4f m = pose.last().pose();
        float y = FLOOR + (TOP - FLOOR) * fill;
        int glow = LightTexture.FULL_BRIGHT;
        float u0 = sprite.getU(MIN), u1 = sprite.getU(MAX), v0 = sprite.getV(MIN), v1 = sprite.getV(MAX);

        // surface
        quad(vc, pose, m, MIN, y, MIN, MIN, y, MAX, MAX, y, MAX, MAX, y, MIN, u0, v0, u1, v1, glow, 0, 1, 0);
    }

    private static void quad(VertexConsumer vc, PoseStack pose, Matrix4f m,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float u0, float v0, float u1, float v1, int light, float nx, float ny, float nz) {
        vertex(vc, pose, m, x0, y0, z0, u0, v0, light, nx, ny, nz);
        vertex(vc, pose, m, x1, y1, z1, u0, v1, light, nx, ny, nz);
        vertex(vc, pose, m, x2, y2, z2, u1, v1, light, nx, ny, nz);
        vertex(vc, pose, m, x3, y3, z3, u1, v0, light, nx, ny, nz);
    }

    private static void vertex(VertexConsumer vc, PoseStack pose, Matrix4f m, float x, float y, float z,
                               float u, float v, int light, float nx, float ny, float nz) {
        vc.addVertex(m, x, y, z).setColor(1f, 1f, 1f, 0.9f).setUv(u, v).setLight(light).setNormal(pose.last(), nx, ny, nz);
    }
}
