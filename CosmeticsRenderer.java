package com.example.cosmetics;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Draws equipped cosmetics for the local player.
 * In RenderWorldLastEvent the origin is the player's interpolated feet position.
 */
public class CosmeticsRenderer {

    private final Minecraft mc = Minecraft.getMinecraft();

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        EntityPlayerSP p = mc.thePlayer;
        if (p == null || !CosmeticsRegistry.hasAnything()) return;
        Ctx c = fromPlayer(p, event.partialTicks);
        c.firstPerson = mc.gameSettings.thirdPersonView == 0;
        drawAll(c);
    }

    public static Ctx fromPlayer(EntityPlayer p, float pt) {
        Ctx c = new Ctx();
        c.t = p.ticksExisted + pt;
        c.bodyYaw = p.prevRenderYawOffset + (p.renderYawOffset - p.prevRenderYawOffset) * pt;
        c.headYaw = p.prevRotationYawHead + (p.rotationYawHead - p.prevRotationYawHead) * pt;
        c.headPitch = p.prevRotationPitch + (p.rotationPitch - p.prevRotationPitch) * pt;
        c.sneak = p.isSneaking();
        c.onGround = p.onGround;

        // same maths as vanilla's cape layer
        double d0 = p.prevChasingPosX + (p.chasingPosX - p.prevChasingPosX) * pt - (p.prevPosX + (p.posX - p.prevPosX) * pt);
        double d1 = p.prevChasingPosY + (p.chasingPosY - p.prevChasingPosY) * pt - (p.prevPosY + (p.posY - p.prevPosY) * pt);
        double d2 = p.prevChasingPosZ + (p.chasingPosZ - p.prevChasingPosZ) * pt - (p.prevPosZ + (p.posZ - p.prevPosZ) * pt);
        double d3 = Math.sin(c.bodyYaw * Math.PI / 180.0);
        double d4 = -Math.cos(c.bodyYaw * Math.PI / 180.0);
        float f1 = MathHelper.clamp_float((float) d1 * 10f, -6f, 32f);
        float f2 = (float) (d0 * d3 + d2 * d4) * 100f;
        float f3 = (float) (d0 * d4 - d2 * d3) * 100f;
        if (f2 < 0f) f2 = 0f;
        float f4 = p.prevCameraYaw + (p.cameraYaw - p.prevCameraYaw) * pt;
        f1 += Math.sin((p.prevDistanceWalkedModified + (p.distanceWalkedModified - p.prevDistanceWalkedModified) * pt) * 6f) * 32f * f4;
        if (c.sneak) f1 += 25f;
        c.capeAngle = 6f + f2 / 2f + f1;
        c.capeSide = f3;
        return c;
    }

    /** Draws everything that is equipped. Origin must be the player's feet. Also used by the GUI preview. */
    public static void drawAll(Ctx c) {
        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1f, 1f, 1f, 1f);

        for (Cosmetic cos : CosmeticsRegistry.equippedList()) {
            if (c.firstPerson && cos.frame != Cosmetic.Frame.WORLD) continue;
            GlStateManager.pushMatrix();
            switch (cos.frame) {
                case BODY:
                    GlStateManager.rotate(-c.bodyYaw, 0f, 1f, 0f);
                    break;
                case HEAD:
                    GlStateManager.rotate(-c.bodyYaw, 0f, 1f, 0f);
                    GlStateManager.translate(0f, c.sneak ? 1.22f : 1.40f, c.sneak ? 0.12f : 0f);
                    GlStateManager.rotate(-(c.headYaw - c.bodyYaw), 0f, 1f, 0f);
                    GlStateManager.rotate(c.headPitch, 1f, 0f, 0f);
                    break;
                default:
                    break;
            }
            cos.drawer.draw(c);
            GlStateManager.popMatrix();
        }

        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }
}
