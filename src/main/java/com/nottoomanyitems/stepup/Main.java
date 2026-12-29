package com.nottoomanyitems.stepup;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.multiplayer.ServerData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Main implements ClientModInitializer {

    public static final String MODNAME = "StepUp";
    public static final String MODID = "stepup";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODNAME);

    @Override
    public void onInitializeClient() {
        ConfigHandler.load(FabricLoader.getInstance().getConfigDir().resolve(MODID + ".json"));

        StepChanger stepChanger = new StepChanger();
        stepChanger.setKeyBindings();
        ClientTickEvents.END_CLIENT_TICK.register(stepChanger);

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            ServerData serverData = client.getCurrentServer();
            StepChanger.serverName = serverData != null ? serverData.name : "localserver";
            LOGGER.info("Connected to {}", StepChanger.serverName);
            StepChanger.firstRun = true;
            ConfigHandler.loadConfigForServer(StepChanger.serverName);
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            StepChanger.autoJumpState = -1;
            StepChanger.serverName = null;
            StepChanger.firstRun = true;
        });
    }
}
