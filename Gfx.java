package com.example.cosmetics;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

/** Tiny batching helper: call begin(), add many quads/boxes, then end() draws them in one go. */
public final class Gfx {

    private Gfx() {}

    private static final float[] C = new float[24];

    public static void begin() {
        Tessellator.getInstance().getWorldRenderer().begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
    }

    public static void end() {
        Tessellator.getInstance().draw();
    }

    private static void v(float x, float y, float z, float r, float g, float b, float a) {
        WorldRenderer w = Tessellator.getInstance().getWorldRenderer();
        w.pos(x, y, z).color(r, g, b, a).endVertex();
    }

    public static void quad(float r, float g, float b, float a,
                            float ax, float ay, float az,
                            float bx, float by, float bz,
                            float cx, float cy, float cz,
                            float dx, float dy, float dz) {
        v(ax, ay, az, r, g, b, a);
        v(bx, by, bz, r, g, b, a);
        v(cx, cy, cz, r, g, b, a);
        v(dx, dy, dz, r, g, b, a);
    }

    /** Axis-aligned box from min/max corners. */
    public static void box(float x1, float y1, float z1, float x2, float y2, float z2,
                           float r, float g, float b) {
        rbox((x1 + x2) / 2f, (y1 + y2) / 2f, (z1 + z2) / 2f,
                (x2 - x1) / 2f, (y2 - y1) / 2f, (z2 - z1) / 2f, 0f, 0f, r, g, b, 1f);
    }

    /**
     * Box with half-sizes (hx,hy,hz) centred at (cx,cy,cz), first rotated around Z by rotZ (radians),
     * then around Y by rotY (radians). Faces get fixed shading so it reads as 3D without lighting.
     */
    public static void rbox(float cx, float cy, float cz, float hx, float hy, float hz,
                            float rotZ, float rotY, float r, float g, float b, float a) {
        float cZ = (float) Math.cos(rotZ), sZ = (float) Math.sin(rotZ);
        float cY = (float) Math.cos(rotY), sY = (float) Math.sin(rotY);
        for (int i = 0; i < 8; i++) {
            float lx = (i & 1) == 0 ? -hx : hx;
            float ly = (i & 2) == 0 ? -hy : hy;
            float lz = (i & 4) == 0 ? -hz : hz;
            float x1 = lx * cZ - ly * sZ;
            float y1 = lx * sZ + ly * cZ;
            float x2 = x1 * cY + lz * sY;
            float z2 = -x1 * sY + lz * cY;
            C[i * 3] = cx + x2;
            C[i * 3 + 1] = cy + y1;
            C[i * 3 + 2] = cz + z2;
        }
        face(2, 3, 7, 6, 1.00f, r, g, b, a); // +y
        face(0, 1, 5, 4, 0.55f, r, g, b, a); // -y
        face(4, 5, 7, 6, 0.85f, r, g, b, a); // +z
        face(0, 1, 3, 2, 0.85f, r, g, b, a); // -z
        face(1, 3, 7, 5, 0.72f, r, g, b, a); // +x
        face(0, 2, 6, 4, 0.72f, r, g, b, a); // -x
    }

    private static void face(int i0, int i1, int i2, int i3, float s,
                             float r, float g, float b, float a) {
        vi(i0, r * s, g * s, b * s, a);
        vi(i1, r * s, g * s, b * s, a);
        vi(i2, r * s, g * s, b * s, a);
        vi(i3, r * s, g * s, b * s, a);
    }

    private static void vi(int i, float r, float g, float b, float a) {
        v(C[i * 3], C[i * 3 + 1], C[i * 3 + 2], r, g, b, a);
    }
}
