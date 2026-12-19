package com.example.cosmetics;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

@Mod(modid = CosmeticsMod.MODID, name = "Cosmetics Mod", version = "2.0",
        clientSideOnly = true, acceptedMinecraftVersions = "[1.8.9]")
public class CosmeticsMod {

    public static final String MODID = "cosmeticsmod";
    public static KeyBinding openKey;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        CosmeticsRegistry.init(event.getModConfigurationDirectory());
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        openKey = new KeyBinding("Open Cosmetics Menu", Keyboard.KEY_K, "Cosmetics");
        ClientRegistry.registerKeyBinding(openKey);

        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new CosmeticsRenderer());
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (openKey.isPressed() && mc.currentScreen == null && mc.thePlayer != null) {
            mc.displayGuiScreen(new CosmeticsGui());
        }
    }
}
