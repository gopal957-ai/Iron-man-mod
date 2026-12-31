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

        context.fill(x, y, x + 136, y + 28, 0x66001E3C);
        context.drawBorder(x, y, 136, 28, 0xFF2CE8FF);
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
