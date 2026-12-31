package com.ironman;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;

public class MissileRenderer extends FlyingItemEntityRenderer<MissileEntity> {
    public MissileRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, 1.25f, true);
    }
}
