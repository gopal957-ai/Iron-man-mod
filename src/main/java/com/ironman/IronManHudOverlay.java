package com.ironman;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.item.ItemStack;

public class IronManHudOverlay {
    public static void render(DrawContext context, RenderTickCounter tickCounter) {
        if (!IronManClient.hudVisible) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) {
            return;
        }

        int charge = findCharge(client);
        int x = 12;
        int y = 12;
        int w = 136;
        int h = 28;

        // Background
        context.fill(x, y, x + w, y + h, 0x66001E3C);

        // Holographic border (4 lines)
        int border = 0xFF2CE8FF;
        context.fill(x, y, x + w, y + 1, border);
        context.fill(x, y + h - 1, x + w, y + h, border);
        context.fill(x, y, x + 1, y + h, border);
        context.fill(x + w - 1, y, x + w, y + h, border);

        context.drawTextWithShadow(client.textRenderer, "ARC REACTOR: " + charge + "%", x + 8, y + 6, 0x7CF6FF);

        int barWidth = (int) ((charge / 100.0) * 120);
        context.fill(x + 8, y + 18, x + 128, y + 23, 0x44114466);
        context.fill(x + 8, y + 18, x + 8 + Math.max(0, Math.min(120, barWidth)), y + 23, 0xFF2CE8FF);
    }

    private static int findCharge(MinecraftClient client) {
        for (ItemStack stack : client.player.getInventory().main) {
            if (stack.getItem() instanceof ArcReactorItem) {
                return IronManMod.getReactorCharge(stack);
            }
        }
        for (ItemStack stack : client.player.getInventory().offHand) {
            if (stack.getItem() instanceof ArcReactorItem) {
                return IronManMod.getReactorCharge(stack);
            }
        }
        return 0;
    }
}
