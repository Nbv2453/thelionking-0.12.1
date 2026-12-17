package de.hugosmp.hub;

import com.mojang.blaze3d.platform.InputConstants;
import de.hugosmp.hub.ui.HubScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class HubClient implements ClientModInitializer {
    public static final String ID = "thelionking";
    private static KeyMapping openKey;
    private static boolean pendingNotice = false;

    @Override
    public void onInitializeClient() {
        HubTheme.load();
        HubMusic.load();
        HubRemote.load();
        HubNotes.load();
        HubCommands.load();
        HubAdvent.load();
        de.hugosmp.hub.feature.SellMacro.load();
        de.hugosmp.hub.feature.CrosshairMod.load();
        de.hugosmp.hub.feature.CrosshairMod.register();
        de.hugosmp.hub.feature.HudMod.load();
        de.hugosmp.hub.feature.HudMod.register();
        de.hugosmp.hub.feature.SoundMod.load();
        de.hugosmp.hub.feature.SoundMod.warmup();
        ModRegistry.init();
        HubProfiles.load();

        // 1.21.11: KeyMapping braucht eine Category (Identifier statt ResourceLocation)
        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(ID, "main"));
        openKey = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.thelionking.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, cat));

        // Tastenkürzel zum Ein-/Ausschalten (standardmäßig ungebunden, in der Steuerung belegbar)
        KeyMapping kSell = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.thelionking.toggle_sell", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, cat));
        KeyMapping kCross = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.thelionking.toggle_crosshair", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, cat));
        KeyMapping kHud = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.thelionking.toggle_hud", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, cat));

        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> { pendingNotice = true; de.hugosmp.hub.feature.SoundMod.onJoin(); });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (pendingNotice && mc.player != null) {
                pendingNotice = false;
                int n = HubAdvent.availableCount();
                if (n > 0) mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal("[Hub] Adventskalender: " + n + (n == 1 ? " Türchen wartet" : " Türchen warten") + " auf dich!"), false);
            }
            while (kSell.consumeClick()) {
                var c = de.hugosmp.hub.feature.SellMacro.C; c.enabled = !c.enabled; de.hugosmp.hub.feature.SellMacro.save(); toast(mc, "Sell-Makro", c.enabled);
            }
            while (kCross.consumeClick()) {
                var c = de.hugosmp.hub.feature.CrosshairMod.C; c.enabled = !c.enabled; de.hugosmp.hub.feature.CrosshairMod.save(); toast(mc, "Crosshair", c.enabled);
            }
            while (kHud.consumeClick()) {
                var c = de.hugosmp.hub.feature.HudMod.C; c.enabled = !c.enabled; de.hugosmp.hub.feature.HudMod.save(); toast(mc, "HUD-Anzeigen", c.enabled);
            }
            HubJukebox.tick(mc);
            de.hugosmp.hub.feature.SoundMod.tick(mc);
            de.hugosmp.hub.feature.SellMacro.tick(mc);
            while (openKey.consumeClick()) {
                if (mc.screen == null) mc.setScreen(new HubScreen(null));
            }
        });
    }

    private static void toast(Minecraft mc, String name, boolean on) {
        if (mc.player != null) mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal(name + ": " + (on ? "AN" : "AUS")), true);
    }
}
