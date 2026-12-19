package com.example.cosmetics;

/** Everything a cosmetic needs to know to draw itself for one frame. */
public class Ctx {
    public float t;                 // animation time in ticks
    public float bodyYaw;           // degrees
    public float headYaw;           // degrees
    public float headPitch;         // degrees
    public boolean sneak;
    public boolean onGround = true;
    public float capeAngle = 8f;    // cape swing (degrees)
    public float capeSide = 0f;
    public float orbitScale = 1f;   // < 1 shrinks companion orbits (used by the GUI preview)
    public boolean firstPerson;
}
