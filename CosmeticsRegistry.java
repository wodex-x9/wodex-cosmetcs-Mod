package com.example.cosmetics;

import com.example.cosmetics.Cosmetic.Category;
import com.example.cosmetics.Cosmetic.Frame;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/** All available cosmetics + what is currently equipped (saved to config/cosmeticsmod.properties). */
public class CosmeticsRegistry {

    public static final List<Cosmetic> ALL = new ArrayList<Cosmetic>();
    private static final Map<Category, Cosmetic> EQUIPPED = new EnumMap<Category, Cosmetic>(Category.class);
    private static File file;

    static {
        // ---- Wings
        reg("angel_white", "Angel Wings", Category.WINGS, Frame.BODY, 0xFFFFFFFF, 0xFF9FB2CC,
                c -> Models.featherWings(c, 0));
        reg("raven_black", "Raven Wings", Category.WINGS, Frame.BODY, 0xFF3A3A48, 0xFF050508,
                c -> Models.featherWings(c, 1));
        reg("dusk_duo", "Dusk Wings", Category.WINGS, Frame.BODY, 0xFFFFFFFF, 0xFF101018,
                c -> Models.featherWings(c, 2));
        reg("frost_voxel", "Frostbyte Wings", Category.WINGS, Frame.BODY, 0xFF8FE8F5, 0xFF1C3A8C,
                c -> Models.voxelWings(c,
                        new float[]{0.10f, 0.22f, 0.55f}, new float[]{0.30f, 0.55f, 0.90f},
                        new float[]{0.55f, 0.90f, 0.95f}, new float[]{0.85f, 0.95f, 1.00f}));
        reg("ember_voxel", "Ember Wings", Category.WINGS, Frame.BODY, 0xFFFFC04A, 0xFF6A0E0E,
                c -> Models.voxelWings(c,
                        new float[]{0.35f, 0.05f, 0.05f}, new float[]{0.85f, 0.30f, 0.08f},
                        new float[]{1.00f, 0.55f, 0.15f}, new float[]{1.00f, 0.90f, 0.40f}));

        // ---- Cloaks
        reg("cloak_royal", "Royal Cloak", Category.CLOAKS, Frame.BODY, 0xFFD9B23A, 0xFF8A0E1A,
                c -> Models.cloak(c, Models.ROYAL));
        reg("cloak_stars", "Midnight Stars Cloak", Category.CLOAKS, Frame.BODY, 0xFF2B2F7A, 0xFF07081A,
                c -> Models.cloak(c, Models.STARS));
        reg("cloak_neon", "Neon Spirit Cloak", Category.CLOAKS, Frame.BODY, 0xFF35E0FF, 0xFF05102A,
                c -> Models.cloak(c, Models.NEON));
        reg("cloak_rainbow", "Rainbow Cloak", Category.CLOAKS, Frame.BODY, 0xFFFF5E8A, 0xFF4E8BFF,
                c -> Models.cloak(c, Models.RAINBOW));

        // ---- Companions
        reg("dragon_white", "White Dragon", Category.COMPANIONS, Frame.WORLD, 0xFFFFFFFF, 0xFF9AA4B8,
                c -> Models.dragon(c, new float[]{0.95f, 0.95f, 0.98f},
                        new float[]{0.88f, 0.88f, 0.93f}, new float[]{0.80f, 0.80f, 0.86f}));
        reg("dragon_black", "Shadow Dragon", Category.COMPANIONS, Frame.WORLD, 0xFF4A3A66, 0xFF08080C,
                c -> Models.dragon(c, new float[]{0.08f, 0.08f, 0.10f},
                        new float[]{0.28f, 0.12f, 0.38f}, new float[]{0.18f, 0.08f, 0.26f}));
        reg("ghost", "Friendly Ghost", Category.COMPANIONS, Frame.WORLD, 0xFFF2F2FF, 0xFF7C86A8,
                Models::ghost);
        reg("orbs", "Arcane Orbs", Category.COMPANIONS, Frame.WORLD, 0xFFFF6BF0, 0xFF2AD8FF,
                Models::orbs);

        // ---- Accessories
        reg("halo", "Golden Halo", Category.ACCESSORIES, Frame.HEAD, 0xFFFFF2A0, 0xFFD9A400,
                Models::halo);
        reg("crown", "Gold Crown", Category.ACCESSORIES, Frame.HEAD, 0xFFFFE066, 0xFF9A6B00,
                Models::crown);
        reg("horns", "Devil Horns", Category.ACCESSORIES, Frame.HEAD, 0xFFFF4A3A, 0xFF4A0505,
                Models::horns);
    }

    private static void reg(String id, String name, Category cat, Frame frame,
                            int top, int bottom, Cosmetic.Drawer d) {
        ALL.add(new Cosmetic(id, name, cat, frame, top, bottom, d));
    }

    public static List<Cosmetic> in(Category cat) {
        List<Cosmetic> out = new ArrayList<Cosmetic>();
        for (Cosmetic c : ALL) if (c.category == cat) out.add(c);
        return out;
    }

    public static Cosmetic equipped(Category cat) { return EQUIPPED.get(cat); }

    public static List<Cosmetic> equippedList() { return new ArrayList<Cosmetic>(EQUIPPED.values()); }

    public static boolean hasAnything() { return !EQUIPPED.isEmpty(); }

    /** Click on a cosmetic: equip it, or unequip it if it's already equipped. */
    public static void toggle(Cosmetic c) {
        if (EQUIPPED.get(c.category) == c) EQUIPPED.remove(c.category);
        else EQUIPPED.put(c.category, c);
        save();
    }

    public static void clear() {
        EQUIPPED.clear();
        save();
    }

    // ------------------------------------------------------------ persistence

    public static void init(File configDir) {
        file = new File(configDir, "cosmeticsmod.properties");
        load();
    }

    private static void load() {
        if (file == null || !file.exists()) return;
        FileInputStream in = null;
        try {
            in = new FileInputStream(file);
            Properties p = new Properties();
            p.load(in);
            for (Category cat : Category.values()) {
                String id = p.getProperty(cat.name());
                if (id == null) continue;
                for (Cosmetic c : ALL) {
                    if (c.category == cat && c.id.equals(id)) EQUIPPED.put(cat, c);
                }
            }
        } catch (IOException ignored) {
        } finally {
            try { if (in != null) in.close(); } catch (IOException ignored) {}
        }
    }

    private static void save() {
        if (file == null) return;
        FileOutputStream out = null;
        try {
            Properties p = new Properties();
            for (Map.Entry<Category, Cosmetic> e : EQUIPPED.entrySet()) {
                p.setProperty(e.getKey().name(), e.getValue().id);
            }
            out = new FileOutputStream(file);
            p.store(out, "Cosmetics Mod");
        } catch (IOException ignored) {
        } finally {
            try { if (out != null) out.close(); } catch (IOException ignored) {}
        }
    }
}
