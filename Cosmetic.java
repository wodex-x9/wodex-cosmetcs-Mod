package com.example.cosmetics;

public class Cosmetic {

    public enum Category {
        WINGS("Wings"), CLOAKS("Cloaks"), COMPANIONS("Companions"), ACCESSORIES("Accessories");
        public final String label;
        Category(String label) { this.label = label; }
    }

    /** Which coordinate frame the cosmetic is drawn in. */
    public enum Frame {
        BODY,   // origin at feet, rotated with the player's body
        HEAD,   // origin at the neck, rotated with the head
        WORLD   // origin at the feet, not rotated (orbiting things)
    }

    public interface Drawer { void draw(Ctx ctx); }

    public final String id;
    public final String name;
    public final Category category;
    public final Frame frame;
    public final int iconTop, iconBottom;   // ARGB colours for the card in the menu
    public final Drawer drawer;

    public Cosmetic(String id, String name, Category category, Frame frame,
                    int iconTop, int iconBottom, Drawer drawer) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.frame = frame;
        this.iconTop = iconTop;
        this.iconBottom = iconBottom;
        this.drawer = drawer;
    }
}
