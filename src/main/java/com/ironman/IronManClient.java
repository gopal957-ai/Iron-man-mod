package com.ironman;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class IronManClient implements ClientModInitializer {
    public static boolean hudVisible = true;

    private static KeyBinding suitMenuKey;
    private static KeyBinding powerMenuKey;
    private static KeyBinding hudToggleKey;

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(IronManMod.MISSILE_ENTITY, MissileRenderer::new);
        HudRenderCallback.EVENT.register(IronManHudOverlay::render);

        suitMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.ironman.suit_menu",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "category.ironman"
        ));

        powerMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.ironman.power_menu",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_Y,
            "category.ironman"
        ));

        hudToggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.ironman.hud_toggle",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            "category.ironman"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) {
                return;
            }
            while (suitMenuKey.wasPressed()) {
                client.setScreen(new SuitRadialScreen());
            }
            while (powerMenuKey.wasPressed()) {
                client.setScreen(new PowerRadialScreen());
            }
            while (hudToggleKey.wasPressed()) {
                hudVisible = !hudVisible;
            }
        });
    }
}
