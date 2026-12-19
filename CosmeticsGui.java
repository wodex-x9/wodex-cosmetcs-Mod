package com.example.cosmetics;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.EnumChatFormatting;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class CosmeticsGui extends GuiScreen {

    private static final int ACCENT = 0xFF3DB8F5;

    private static Cosmetic.Category tab = Cosmetic.Category.WINGS; // remembered between openings

    private GuiTextField search;
    private float scroll = 0f;
    private float previewYaw = 155f;
    private float zoom = 1f;
    private boolean dragging;
    private int lastDragX;

    // layout (computed in initGui)
    private final int tabY = 28;
    private final int contentTop = 52;
    private int contentBottom, leftX0, leftX1, gx0, gx1, gridTop;
    private int cols = 3, cardW = 120;
    private final int cardH = 92, gap = 8;

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        buttonList.clear();

        contentBottom = height - 42;
        leftX0 = 20;
        leftX1 = Math.max(leftX0 + 140, Math.min(230, width / 3));
        gx0 = leftX1 + 14;
        gx1 = width - 20;
        gridTop = contentTop + 28;

        int gridW = gx1 - gx0;
        cols = Math.max(1, Math.min(4, (gridW + gap) / (130 + gap)));
        cardW = (gridW - (cols - 1) * gap) / cols;

        String old = search != null ? search.getText() : "";
        search = new GuiTextField(0, fontRendererObj, gx0, contentTop, gx1 - gx0, 20);
        search.setMaxStringLength(30);
        search.setText(old);

        buttonList.add(new GuiButton(1, leftX1 - 24, contentTop + 4, 20, 20, "+"));
        buttonList.add(new GuiButton(2, leftX1 - 24, contentTop + 28, 20, 20, "-"));
        buttonList.add(new GuiButton(3, leftX1 - 24, contentTop + 52, 20, 20, "R"));
        buttonList.add(new GuiButton(10, width / 2 - 155, height - 32, 150, 20, "Unequip All"));
        buttonList.add(new GuiButton(11, width / 2 + 5, height - 32, 150, 20, "Done"));
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public void updateScreen() {
        search.updateCursorCounter();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    // ------------------------------------------------------------ helpers

    private List<Cosmetic> filtered() {
        String q = search.getText().trim().toLowerCase();
        List<Cosmetic> out = new ArrayList<Cosmetic>();
        for (Cosmetic c : CosmeticsRegistry.in(tab)) {
            if (q.isEmpty() || c.name.toLowerCase().contains(q)) out.add(c);
        }
        return out;
    }

    private void scissor(int x0, int y0, int x1, int y1) {
        int f = new ScaledResolution(mc).getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x0 * f, (height - y1) * f, (x1 - x0) * f, (y1 - y0) * f);
    }

    private void outline(int x0, int y0, int x1, int y1, int color) {
        drawRect(x0, y0, x1, y0 + 1, color);
        drawRect(x0, y1 - 1, x1, y1, color);
        drawRect(x0, y0, x0 + 1, y1, color);
        drawRect(x1 - 1, y0, x1, y1, color);
    }

    private int tabStartX() {
        return width / 2 - Cosmetic.Category.values().length * 90 / 2;
    }

    // ------------------------------------------------------------ drawing

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawRect(0, 0, width, height, 0xF0101010);
        drawCenteredString(fontRendererObj, EnumChatFormatting.BOLD + "Cosmetics", width / 2, 10, 0xFFFFFF);

        // tabs
        Cosmetic.Category[] cats = Cosmetic.Category.values();
        int sx = tabStartX();
        for (int i = 0; i < cats.length; i++) {
            int x = sx + i * 90;
            boolean sel = cats[i] == tab;
            boolean hov = mouseX >= x && mouseX < x + 90 && mouseY >= tabY - 4 && mouseY < tabY + 14;
            drawCenteredString(fontRendererObj, cats[i].label, x + 45, tabY, sel ? 0xFFFFFF : hov ? 0xCCCCCC : 0x888888);
            if (sel) drawRect(x + 10, tabY + 12, x + 80, tabY + 14, ACCENT);
        }
        drawRect(0, tabY + 15, width, tabY + 16, 0xFF2A2A2A);

        // preview panel background
        drawRect(leftX0, contentTop, leftX1, contentBottom, 0xFF181818);
        outline(leftX0, contentTop, leftX1, contentBottom, 0xFF333333);

        // search
        search.drawTextBox();
        if (search.getText().isEmpty() && !search.isFocused()) {
            drawString(fontRendererObj, "Search...", gx0 + 4, contentTop + 6, 0x777777);
        }

        // grid
        List<Cosmetic> list = filtered();
        int rows = (list.size() + cols - 1) / cols;
        float maxScroll = Math.max(0, rows * (cardH + gap) - (contentBottom - gridTop));
        scroll = Math.max(0f, Math.min(maxScroll, scroll));

        scissor(gx0, gridTop, gx1, contentBottom);
        Cosmetic eq = CosmeticsRegistry.equipped(tab);
        for (int i = 0; i < list.size(); i++) {
            Cosmetic c = list.get(i);
            int x = gx0 + (i % cols) * (cardW + gap);
            int y = gridTop + (i / cols) * (cardH + gap) - (int) scroll;
            if (y + cardH < gridTop || y > contentBottom) continue;

            boolean sel = c == eq;
            boolean hov = mouseX >= x && mouseX < x + cardW && mouseY >= y && mouseY < y + cardH
                    && mouseY >= gridTop && mouseY < contentBottom;
            drawRect(x, y, x + cardW, y + cardH, hov ? 0xFF2E2E2E : 0xFF232323);
            if (sel) drawRect(x + 1, y + 1, x + cardW - 1, y + cardH - 1, 0x303DB8F5);
            outline(x, y, x + cardW, y + cardH, sel ? ACCENT : 0xFF444444);
            drawGradientRect(x + 6, y + 6, x + cardW - 6, y + cardH - 30, c.iconTop, c.iconBottom);
            drawCenteredString(fontRendererObj, fontRendererObj.trimStringToWidth(c.name, cardW - 8),
                    x + cardW / 2, y + cardH - 22, 0xFFFFFF);
            drawCenteredString(fontRendererObj, sel ? "EQUIPPED" : "Click to equip",
                    x + cardW / 2, y + cardH - 11, sel ? 0x55FF55 : 0x888888);
        }
        GL11.glDisable(GL11.GL_SCISSOR_TEST);

        if (list.isEmpty()) {
            drawCenteredString(fontRendererObj, "Nothing found", (gx0 + gx1) / 2, gridTop + 30, 0x777777);
        }

        // live preview (drawn before the buttons so they stay on top)
        drawPreview(partialTicks);

        drawCenteredString(fontRendererObj, "Drag the preview to rotate", (leftX0 + leftX1) / 2,
                contentBottom - 12, 0x666666);

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void drawPreview(float partialTicks) {
        EntityPlayerSP p = mc.thePlayer;
        if (p == null) return;

        int pw = leftX1 - leftX0, ph = contentBottom - contentTop;
        float scale = ph / 3.9f * zoom;
        int cx = leftX0 + pw / 2;
        int cy = contentBottom - (int) (ph * 0.12f);

        scissor(leftX0 + 1, contentTop + 1, leftX1 - 1, contentBottom - 1);
        GlStateManager.enableDepth();
        GlStateManager.clear(256);
        GlStateManager.enableColorMaterial();
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) cx, (float) cy, 50f);
        GlStateManager.scale(-scale, scale, scale);
        GlStateManager.rotate(180f, 0f, 0f, 1f);

        float oBody = p.renderYawOffset, oPBody = p.prevRenderYawOffset;
        float oYaw = p.rotationYaw, oPYaw = p.prevRotationYaw;
        float oPitch = p.rotationPitch, oPPitch = p.prevRotationPitch;
        float oHead = p.rotationYawHead, oPHead = p.prevRotationYawHead;

        GlStateManager.rotate(135f, 0f, 1f, 0f);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.rotate(-135f, 0f, 1f, 0f);

        p.renderYawOffset = previewYaw;
        p.prevRenderYawOffset = previewYaw;
        p.rotationYaw = previewYaw;
        p.prevRotationYaw = previewYaw;
        p.rotationPitch = 0f;
        p.prevRotationPitch = 0f;
        p.rotationYawHead = previewYaw;
        p.prevRotationYawHead = previewYaw;

        RenderManager rm = mc.getRenderManager();
        rm.setPlayerViewY(180f);
        rm.setRenderShadow(false);
        rm.renderEntityWithPosYaw(p, 0.0, 0.0, 0.0, 0f, 1f);
        rm.setRenderShadow(true);

        Ctx c = new Ctx();
        c.t = p.ticksExisted + partialTicks;
        c.bodyYaw = previewYaw;
        c.headYaw = previewYaw;
        c.headPitch = 0f;
        c.sneak = false;
        c.onGround = true;
        c.capeAngle = 8f;
        c.orbitScale = 0.5f;
        CosmeticsRenderer.drawAll(c);

        p.renderYawOffset = oBody;
        p.prevRenderYawOffset = oPBody;
        p.rotationYaw = oYaw;
        p.prevRotationYaw = oPYaw;
        p.rotationPitch = oPitch;
        p.prevRotationPitch = oPPitch;
        p.rotationYawHead = oHead;
        p.prevRotationYawHead = oPHead;

        GlStateManager.popMatrix();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GlStateManager.disableTexture2D();
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GlStateManager.disableDepth();
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    // ------------------------------------------------------------ input

    @Override
    protected void actionPerformed(GuiButton b) throws IOException {
        switch (b.id) {
            case 1: zoom = Math.min(2f, zoom + 0.15f); break;
            case 2: zoom = Math.max(0.5f, zoom - 0.15f); break;
            case 3: zoom = 1f; previewYaw = 155f; break;
            case 10: CosmeticsRegistry.clear(); break;
            case 11: mc.displayGuiScreen(null); break;
            default: break;
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        super.mouseClicked(mouseX, mouseY, button);
        search.mouseClicked(mouseX, mouseY, button);
        if (button != 0) return;

        // tabs
        if (mouseY >= tabY - 4 && mouseY < tabY + 14) {
            int i = (mouseX - tabStartX()) / 90;
            Cosmetic.Category[] cats = Cosmetic.Category.values();
            if (mouseX >= tabStartX() && i >= 0 && i < cats.length) {
                tab = cats[i];
                scroll = 0f;
                return;
            }
        }

        // cards
        if (mouseX >= gx0 && mouseX < gx1 && mouseY >= gridTop && mouseY < contentBottom) {
            int col = (mouseX - gx0) / (cardW + gap);
            int inX = (mouseX - gx0) - col * (cardW + gap);
            int yy = mouseY - gridTop + (int) scroll;
            int row = yy / (cardH + gap);
            int inY = yy - row * (cardH + gap);
            if (col < cols && inX < cardW && inY < cardH) {
                List<Cosmetic> list = filtered();
                int idx = row * cols + col;
                if (idx >= 0 && idx < list.size()) CosmeticsRegistry.toggle(list.get(idx));
            }
        }

        // start rotating the preview
        if (mouseX >= leftX0 && mouseX < leftX1 && mouseY >= contentTop && mouseY < contentBottom) {
            dragging = true;
            lastDragX = mouseX;
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long time) {
        if (dragging) {
            previewYaw += (mouseX - lastDragX) * 1.2f;
            lastDragX = mouseX;
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        super.mouseReleased(mouseX, mouseY, state);
        dragging = false;
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d != 0) scroll -= Integer.signum(d) * 24;
    }

    @Override
    protected void keyTyped(char ch, int code) throws IOException {
        if (code == Keyboard.KEY_ESCAPE) {
            super.keyTyped(ch, code);
            return;
        }
        if (search.isFocused()) {
            search.textboxKeyTyped(ch, code);
            scroll = 0f;
            return;
        }
        if (code == CosmeticsMod.openKey.getKeyCode()) {
            mc.displayGuiScreen(null);
        }
    }
}
