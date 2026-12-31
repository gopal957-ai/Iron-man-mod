package com.ironman;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public class PowerRadialScreen extends Screen {
    public PowerRadialScreen() {
        super(Text.literal("Select Power"));
    }

    @Override
    protected void init() {
        PowerType[] powers = PowerType.values();
        int cx = this.width / 2;
        int cy = this.height / 2;
        int radius = 86;

        for (int i = 0; i < powers.length; i++) {
            double angle = (2 * Math.PI * i) / powers.length - Math.PI / 2;
            int bx = cx + (int) (Math.cos(angle) * radius) - 54;
            int by = cy + (int) (Math.sin(angle) * radius) - 10;

            PowerType power = powers[i];
            this.addDrawableChild(ButtonWidget.builder(Text.literal(power.getLabel()), btn -> {
                MinecraftClient client = MinecraftClient.getInstance();
                if (client.player != null && client.getServer() != null) {
                    ServerPlayerEntity serverPlayer = client.getServer().getPlayerManager().getPlayer(client.player.getUuid());
                    if (serverPlayer != null) {
                        IronManMod.triggerPowerAction(serverPlayer, power);
                    }
                }
                this.close();
            }).dimensions(bx, by, 108, 20).build());
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x88001A33);
        context.drawCenteredTextWithShadow(this.textRenderer, "POWERS / WEAPONS (Y)", this.width / 2, this.height / 2 - 118, 0x38F2FF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
