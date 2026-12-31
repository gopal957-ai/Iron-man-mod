package com.ironman;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class SuitRadialScreen extends Screen {
    public SuitRadialScreen() {
        super(Text.literal("Select Suit"));
    }

    @Override
    protected void init() {
        SuitType[] suits = SuitType.values();
        int cx = this.width / 2;
        int cy = this.height / 2;
        int radius = 82;

        for (int i = 0; i < suits.length; i++) {
            double angle = (2 * Math.PI * i) / suits.length - Math.PI / 2;
            int bx = cx + (int) (Math.cos(angle) * radius) - 46;
            int by = cy + (int) (Math.sin(angle) * radius) - 10;

            SuitType suit = suits[i];
            this.addDrawableChild(ButtonWidget.builder(Text.literal(suit.name()), btn -> {
                MinecraftClient client = MinecraftClient.getInstance();
                if (client.player != null) {
                    IronManMod.triggerSuitAction(client.player, suit, true);
                }
                this.close();
            }).dimensions(bx, by, 92, 20).build());
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x88001428);
        context.drawCenteredTextWithShadow(this.textRenderer, "SUIT SELECT (R)", this.width / 2, this.height / 2 - 115, 0x38F2FF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
