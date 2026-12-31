package com.ironman;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

public class ArcReactorItem extends Item {
    public static final int MAX_CHARGE = 1000;

    public ArcReactorItem(Settings settings) {
        super(settings.maxCount(1).maxDamage(MAX_CHARGE));
    }

    public static int getRemainingCharge(ItemStack stack) {
        if (!(stack.getItem() instanceof ArcReactorItem)) return 0;
        return Math.max(0, stack.getMaxDamage() - stack.getDamage());
    }

    public static boolean consumeCharge(ItemStack stack, int amount) {
        if (!(stack.getItem() instanceof ArcReactorItem)) return false;
        int remaining = getRemainingCharge(stack);
        if (remaining < amount) return false;
        stack.setDamage(Math.min(stack.getMaxDamage(), stack.getDamage() + amount));
        return true;
    }

    @Override
    public void appendTooltip(
        ItemStack stack,
        TooltipContext context,
        List<Text> tooltip,
        TooltipType type
    ) {
        int remaining = getRemainingCharge(stack);
        tooltip.add(
            Text.literal("Arc Power: " + remaining + " / " + MAX_CHARGE)
                .formatted(remaining > 150 ? Formatting.AQUA : Formatting.RED)
        );
        tooltip.add(
            Text.literal("Depleted reactors must be replaced.")
                .formatted(Formatting.GRAY)
        );
    }
}
