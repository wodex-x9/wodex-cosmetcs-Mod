package com.example.cosmetics;

import net.minecraft.client.renderer.GlStateManager;

/** Procedural geometry for every cosmetic (no texture files needed). */
public final class Models {

    private Models() {}

    private static float sin(double a) { return (float) Math.sin(a); }
    private static float cos(double a) { return (float) Math.cos(a); }
    private static float rad(double deg) { return (float) Math.toRadians(deg); }
    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    private static float hash(int x, int y) {
        int h = x * 73856093 ^ y * 19349663;
        h ^= (h >>> 13);
        h *= 0x5bd1e995;
        h ^= (h >>> 15);
        return (h & 0xFFFF) / 65535f;
    }

    /** Pushes a matrix positioned at the upper back (shoulder height). Caller must popMatrix(). */
    private static void mountBack(Ctx c) {
        GlStateManager.pushMatrix();
        float extra = CosmeticsRegistry.equipped(Cosmetic.Category.CLOAKS) != null ? 0.05f : 0f;
        if (c.sneak) {
            GlStateManager.translate(0f, 1.12f, -0.26f - extra);
            GlStateManager.rotate(22f, 1f, 0f, 0f);
        } else {
            GlStateManager.translate(0f, 1.38f, -0.14f - extra);
        }
    }

    // ================================================================ FEATHER WINGS

    private static final float[] FEATHER_LEN = {0.70f, 0.90f, 1.05f, 1.15f, 1.05f, 0.80f};
    private static final float[] WHITE = {0.97f, 0.97f, 0.97f};
    private static final float[] BLACK = {0.08f, 0.08f, 0.10f};

    /** style: 0 = white, 1 = black, 2 = black & white. */
    public static void featherWings(Ctx c, int style) {
        float flap = c.onGround ? sin(c.t * 0.12) * 4f : sin(c.t * 0.45) * 22f;
        mountBack(c);
        for (int side = 0; side < 2; side++) {
            GlStateManager.pushMatrix();
            if (side == 1) GlStateManager.scale(-1f, 1f, 1f);
            GlStateManager.rotate(32f + flap, 0f, 1f, 0f);
            Gfx.begin();
            for (int i = 0; i < FEATHER_LEN.length; i++) {
                float ang = rad(-35 + i * 20);
                float[] col = style == 0 ? WHITE : style == 1 ? BLACK : (i % 2 == 0 ? WHITE : BLACK);
                feather(ang, FEATHER_LEN[i], 0.085f, i * 0.004f, col);
            }
            Gfx.end();
            GlStateManager.popMatrix();
        }
        GlStateManager.popMatrix();
    }

    private static void feather(float ang, float len, float hw, float z, float[] col) {
        float dx = cos(ang), dy = sin(ang);
        float px = -dy, py = dx;
        float mx = dx * len * 0.45f, my = dy * len * 0.45f;
        Gfx.quad(col[0], col[1], col[2], 1f,
                0f, 0f, z,
                mx + px * hw, my + py * hw, z,
                dx * len, dy * len, z,
                mx - px * hw, my - py * hw, z);
    }

    // ================================================================ VOXEL WINGS

    /** Blocky "pixel" wings: three segmented spars + a dissolving pixel membrane. */
    public static void voxelWings(Ctx c, float[] dark, float[] light, float[] mem, float[] gem) {
        float flap = c.onGround ? sin(c.t * 0.10) * 3f : sin(c.t * 0.40) * 18f;
        final float[] angles = {70f, 22f, -28f};
        final float[] lens = {0.95f, 1.05f, 0.85f};
        final float cs = 0.07f;

        mountBack(c);
        for (int side = 0; side < 2; side++) {
            GlStateManager.pushMatrix();
            if (side == 1) GlStateManager.scale(-1f, 1f, 1f);
            GlStateManager.rotate(35f + flap, 0f, 1f, 0f);
            Gfx.begin();

            // spars (opaque) - alternating light/dark segments give a carved look
            for (int k = 0; k < 3; k++) {
                float a = rad(angles[k]);
                int n = Math.round(lens[k] / 0.12f);
                for (int s = 0; s < n; s++) {
                    float d = (s + 0.5f) * 0.12f;
                    float[] col = (s % 2 == 0) ? dark : light;
                    Gfx.rbox(cos(a) * d, sin(a) * d, 0f, 0.06f, 0.045f, 0.04f, a, 0f,
                            col[0], col[1], col[2], 1f);
                }
            }
            // gem at the root
            Gfx.rbox(0f, 0f, 0f, 0.07f, 0.07f, 0.06f, rad(45), 0f, gem[0], gem[1], gem[2], 1f);

            // pixel membrane (translucent), fading out downwards and outwards
            for (int ix = 1; ix <= 14; ix++) {
                for (int iy = -12; iy <= 13; iy++) {
                    float x = ix * cs, y = iy * cs;
                    float r = (float) Math.sqrt(x * x + y * y);
                    if (r > 1.0f) continue;
                    float angle = (float) Math.toDegrees(Math.atan2(y, x));
                    if (angle > 72f || angle < -62f) continue;
                    float keep = 1f;
                    if (angle < -28f) keep = 1f - (-28f - angle) / 34f;
                    if (r > 0.75f) keep *= 1f - (r - 0.75f) / 0.5f;
                    if (hash(ix, iy) > keep) continue;
                    float alpha = 0.60f * (1f - 0.45f * r);
                    float cr = lerp(mem[0], light[0], r), cg = lerp(mem[1], light[1], r), cb = lerp(mem[2], light[2], r);
                    Gfx.rbox(x, y, -0.015f, cs * 0.45f, cs * 0.45f, 0.01f, 0f, 0f, cr, cg, cb, alpha);
                }
            }
            Gfx.end();
            GlStateManager.popMatrix();
        }
        GlStateManager.popMatrix();
    }

    // ================================================================ CLOAKS

    public interface Pattern { void color(int x, int y, float t, float[] out); }

    private static void set(float[] o, float r, float g, float b) { o[0] = r; o[1] = g; o[2] = b; }

    public static final Pattern ROYAL = (x, y, t, o) -> {
        if (y <= 1) set(o, 0.96f, 0.96f, 0.98f);                                   // fur collar
        else if (x == 0 || x == 9 || y == 15) set(o, 0.92f, 0.76f, 0.20f);         // gold trim
        else if ((x == 4 || x == 5) && y >= 5 && y <= 9) set(o, 0.92f, 0.76f, 0.20f); // emblem
        else if ((y == 7 || y == 8) && x >= 3 && x <= 6) set(o, 0.92f, 0.76f, 0.20f);
        else {
            float s = 0.85f + 0.15f * (hash(x, y) - 0.5f);
            set(o, 0.65f * s, 0.05f * s, 0.10f * s);
        }
    };

    public static final Pattern STARS = (x, y, t, o) -> {
        float k = y / 15f;
        set(o, lerp(0.03f, 0.22f, k), lerp(0.04f, 0.08f, k), lerp(0.12f, 0.38f, k));
        float h = hash(x * 7, y * 13);
        if (h > 0.90f) {
            float tw = 0.6f + 0.4f * sin(t * 0.15 + h * 40);
            set(o, tw, tw, tw);
        }
    };

    public static final Pattern NEON = (x, y, t, o) -> {
        set(o, 0.02f, 0.05f, 0.14f);
        float v = sin(x * 0.9 + y * 0.45 + t * 0.07) + 0.6f * sin(y * 0.8 - t * 0.05);
        float glow = Math.max(0f, Math.min(1f, (v - 0.6f) * 1.5f));
        o[0] = lerp(o[0], 0.15f, glow);
        o[1] = lerp(o[1], 0.90f, glow);
        o[2] = lerp(o[2], 1.00f, glow);
    };

    public static final Pattern RAINBOW = (x, y, t, o) -> {
        int rgb = java.awt.Color.HSBtoRGB(((x + y) / 26f + t * 0.01f) % 1f, 0.85f, 1f);
        set(o, ((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f);
    };

    private static float wave(Ctx c, int row) {
        return -sin(row * 0.45 - c.t * 0.10) * 0.012f * (row / 16f);
    }

    /** A 10x16 "pixel" cape that swings like the vanilla cape. */
    public static void cloak(Ctx c, Pattern p) {
        GlStateManager.pushMatrix();
        if (c.sneak) GlStateManager.translate(0f, 1.34f, -0.20f);
        else GlStateManager.translate(0f, 1.42f, -0.13f);
        GlStateManager.rotate(Math.max(2f, Math.min(88f, c.capeAngle)), 1f, 0f, 0f);
        GlStateManager.rotate(c.capeSide / 2f, 0f, 0f, 1f);

        final float cell = 0.0625f;
        float[] col = new float[3];
        Gfx.begin();
        for (int y = 0; y < 16; y++) {
            float z0 = wave(c, y), z1 = wave(c, y + 1);
            for (int x = 0; x < 10; x++) {
                p.color(x, y, c.t, col);
                float x0 = -0.3125f + x * cell, x1 = x0 + cell;
                float y0 = -y * cell, y1 = y0 - cell;
                Gfx.quad(col[0], col[1], col[2], 1f,
                        x0, y0, z0, x1, y0, z0, x1, y1, z1, x0, y1, z1);
            }
        }
        Gfx.end();
        GlStateManager.popMatrix();
    }

    // ================================================================ COMPANIONS

    /** Moves into an orbit around the player and runs the drawing code facing the direction of travel. */
    private static void orbit(Ctx c, float radius, float height, float speed, float scale, Runnable body) {
        float a = c.t * speed;
        float R = radius * c.orbitScale;
        float y = height + sin(c.t * 0.1) * 0.25f;
        GlStateManager.pushMatrix();
        GlStateManager.translate(cos(rad(a)) * R, y, sin(rad(a)) * R);
        GlStateManager.rotate(-a, 0f, 1f, 0f);
        GlStateManager.scale(scale, scale, scale);
        body.run();
        GlStateManager.popMatrix();
    }

    public static void dragon(final Ctx c, final float[] bd, final float[] mem1, final float[] mem2) {
        orbit(c, 1.9f, 2.4f, 4f, 0.7f, new Runnable() {
            public void run() {
                float r = bd[0], g = bd[1], b = bd[2];
                Gfx.begin();
                Gfx.box(-0.20f, -0.15f, -0.50f, 0.20f, 0.20f, 0.50f, r, g, b);          // body
                Gfx.box(-0.20f, -0.35f, 0.20f, -0.10f, -0.15f, 0.30f, r, g, b);         // legs
                Gfx.box(0.10f, -0.35f, 0.20f, 0.20f, -0.15f, 0.30f, r, g, b);
                Gfx.box(-0.20f, -0.35f, -0.35f, -0.10f, -0.15f, -0.25f, r, g, b);
                Gfx.box(0.10f, -0.35f, -0.35f, 0.20f, -0.15f, -0.25f, r, g, b);
                Gfx.box(-0.09f, 0.08f, 0.45f, 0.09f, 0.40f, 0.62f, r, g, b);            // neck
                Gfx.box(-0.14f, 0.28f, 0.58f, 0.14f, 0.52f, 0.88f, r, g, b);            // head
                Gfx.box(-0.09f, 0.30f, 0.88f, 0.09f, 0.44f, 1.08f, r, g, b);            // snout
                Gfx.box(-0.15f, 0.42f, 0.76f, -0.14f, 0.48f, 0.82f, 0.95f, 0.1f, 0.1f); // eyes
                Gfx.box(0.14f, 0.42f, 0.76f, 0.15f, 0.48f, 0.82f, 0.95f, 0.1f, 0.1f);
                Gfx.box(-0.11f, 0.52f, 0.60f, -0.07f, 0.68f, 0.66f, 0.7f, 0.7f, 0.7f);  // horns
                Gfx.box(0.07f, 0.52f, 0.60f, 0.11f, 0.68f, 0.66f, 0.7f, 0.7f, 0.7f);
                float zs = -0.50f;
                for (int k = 0; k < 5; k++) {                                           // tail
                    float size = 0.16f * (1f - k * 0.17f);
                    float ox = sin(c.t * 0.15 - k * 0.7) * 0.05f * (k + 1);
                    Gfx.box(ox - size, 0.03f - size, zs - 0.25f, ox + size, 0.03f + size, zs, r, g, b);
                    zs -= 0.25f;
                }
                Gfx.end();

                float flap = sin(c.t * 0.30) * 35f;
                for (int side = 0; side < 2; side++) {
                    GlStateManager.pushMatrix();
                    GlStateManager.scale(side == 0 ? 1f : -1f, 1f, 1f);
                    GlStateManager.translate(0.18f, 0.15f, 0.10f);
                    GlStateManager.rotate(flap, 0f, 0f, 1f);
                    Gfx.begin();
                    Gfx.box(0f, -0.03f, -0.03f, 0.95f, 0.03f, 0.03f, r, g, b);
                    Gfx.quad(mem1[0], mem1[1], mem1[2], 1f, 0f, 0f, 0f, 0.95f, 0f, 0f, 0.80f, 0f, -0.35f, 0f, 0f, -0.35f);
                    Gfx.quad(mem2[0], mem2[1], mem2[2], 1f, 0f, 0f, -0.35f, 0.80f, 0f, -0.35f, 0.55f, 0f, -0.62f, 0.10f, 0f, -0.55f);
                    Gfx.end();
                    GlStateManager.popMatrix();
                }
            }
        });
    }

    public static void ghost(final Ctx c) {
        orbit(c, 1.7f, 2.2f, -3f, 0.8f, new Runnable() {
            public void run() {
                final float al = 0.85f;
                Gfx.begin();
                Gfx.rbox(0f, 0.30f, 0f, 0.22f, 0.30f, 0.16f, 0f, 0f, 0.96f, 0.96f, 1f, al);   // body
                Gfx.rbox(0f, 0.78f, 0f, 0.20f, 0.18f, 0.18f, 0f, 0f, 0.98f, 0.98f, 1f, al);   // head
                float arm = sin(c.t * 0.2) * 0.05f;
                Gfx.rbox(-0.31f, 0.38f + arm, 0.05f, 0.08f, 0.08f, 0.08f, 0f, 0f, 0.96f, 0.96f, 1f, al);
                Gfx.rbox(0.31f, 0.38f - arm, 0.05f, 0.08f, 0.08f, 0.08f, 0f, 0f, 0.96f, 0.96f, 1f, al);
                for (int k = 0; k < 4; k++) {                                                  // wavy bottom
                    float x = -0.15f + k * 0.10f;
                    float y = -0.02f + sin(c.t * 0.2 + k * 1.3) * 0.04f;
                    Gfx.rbox(x, y, 0f, 0.05f, 0.06f, 0.12f, 0f, 0f, 0.96f, 0.96f, 1f, al);
                }
                Gfx.rbox(-0.08f, 0.82f, 0.185f, 0.04f, 0.05f, 0.01f, 0f, 0f, 0.05f, 0.05f, 0.08f, 1f); // eyes
                Gfx.rbox(0.08f, 0.82f, 0.185f, 0.04f, 0.05f, 0.01f, 0f, 0f, 0.05f, 0.05f, 0.08f, 1f);
                Gfx.rbox(0f, 0.70f, 0.185f, 0.05f, 0.04f, 0.01f, 0f, 0f, 0.05f, 0.05f, 0.08f, 1f);     // mouth
                Gfx.end();
            }
        });
    }

    public static void orbs(Ctx c) {
        final float[][] cols = {{0.2f, 0.9f, 1f}, {1f, 0.4f, 0.95f}, {1f, 0.9f, 0.3f}};
        for (int k = 0; k < 3; k++) {
            float a = c.t * 5f + k * 120f;
            float R = 1.2f * c.orbitScale;
            float y = 1.0f + 0.6f * (0.5f + 0.5f * sin(c.t * 0.07 + k * 2.1)) + 0.2f;
            GlStateManager.pushMatrix();
            GlStateManager.translate(cos(rad(a)) * R, y, sin(rad(a)) * R);
            Gfx.begin();
            Gfx.rbox(0f, 0f, 0f, 0.08f, 0.08f, 0.08f, c.t * 0.10f, c.t * 0.15f, cols[k][0], cols[k][1], cols[k][2], 1f);
            Gfx.rbox(0f, 0f, 0f, 0.14f, 0.14f, 0.14f, c.t * 0.10f, c.t * 0.15f, cols[k][0], cols[k][1], cols[k][2], 0.30f);
            Gfx.end();
            GlStateManager.popMatrix();
        }
    }

    // ================================================================ ACCESSORIES (origin = neck, +Z = forward)

    public static void halo(Ctx c) {
        float y = 0.72f + sin(c.t * 0.08) * 0.03f;
        float R = 0.34f;
        Gfx.begin();
        for (int k = 0; k < 16; k++) {
            float th = k * (float) (Math.PI * 2 / 16);
            float x = R * cos(th), z = R * sin(th);
            float ry = -(th + (float) (Math.PI / 2));
            Gfx.rbox(x, y, z, 0.085f, 0.018f, 0.022f, 0f, ry, 1f, 0.88f, 0.25f, 1f);
            Gfx.rbox(x, y, z, 0.09f, 0.03f, 0.045f, 0f, ry, 1f, 0.90f, 0.40f, 0.28f);
        }
        Gfx.end();
    }

    public static void crown(Ctx c) {
        final float gr = 0.95f, gg = 0.78f, gb = 0.15f;
        final float h = 0.26f;
        Gfx.begin();
        Gfx.rbox(0f, 0.44f, h, h + 0.02f, 0.05f, 0.025f, 0f, 0f, gr, gg, gb, 1f);
        Gfx.rbox(0f, 0.44f, -h, h + 0.02f, 0.05f, 0.025f, 0f, 0f, gr, gg, gb, 1f);
        Gfx.rbox(h, 0.44f, 0f, 0.025f, 0.05f, h + 0.02f, 0f, 0f, gr, gg, gb, 1f);
        Gfx.rbox(-h, 0.44f, 0f, 0.025f, 0.05f, h + 0.02f, 0f, 0f, gr, gg, gb, 1f);
        float[] pos = {-h, 0f, h};
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                if (i == 1 && j == 1) continue;
                Gfx.rbox(pos[i], 0.56f, pos[j], 0.03f, 0.07f, 0.03f, 0f, 0f, gr, gg, gb, 1f);
            }
        }
        Gfx.rbox(0f, 0.45f, h + 0.03f, 0.03f, 0.03f, 0.012f, 0f, 0f, 0.9f, 0.1f, 0.15f, 1f); // front gem
        Gfx.end();
    }

    public static void horns(Ctx c) {
        Gfx.begin();
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 3; i++) {
                float x = s * (0.16f + 0.045f * i);
                float y = 0.50f + 0.10f * i;
                float half = 0.05f - 0.012f * i;
                float shade = 1f - i * 0.25f;
                Gfx.rbox(x, y, 0.03f, half, 0.07f, half, -s * 0.35f, 0f, 0.80f * shade + 0.1f, 0.05f, 0.05f, 1f);
            }
        }
        Gfx.end();
    }
}
