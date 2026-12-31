package com.ironman;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class IronManMod implements ModInitializer {
    public static final String MOD_ID = "ironman";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Iron Man Fabric Mod initialized!");
    }
}
