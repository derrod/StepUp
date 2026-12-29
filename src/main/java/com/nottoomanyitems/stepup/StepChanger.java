package com.nottoomanyitems.stepup;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class StepChanger implements ClientTickEvents.EndTick {
    public KeyMapping myKey;
    public static int autoJumpState = -1; // 0 StepUp, 1 None, 2 Minecraft
    public static boolean firstRun = true;
    public static String serverName;

    public void setKeyBindings() {
        KeyMapping.Category keyCategory = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(Main.MODID, "stepup")
        );
        myKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.stepup.toggle",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_J,
                keyCategory
        ));
    }

    @Override
    public void onEndTick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null) {
            return;
        }
        processKeyBinds(player);

        AttributeInstance attr = player.getAttribute(Attributes.STEP_HEIGHT);
        if (attr != null) {
            if (player.isShiftKeyDown()) {
                attr.setBaseValue(0.6);
            } else if (autoJumpState == 0 && player.maxUpStep() < 1.0f) {
                attr.setBaseValue(1.25);
            } else if ((autoJumpState == 1 || autoJumpState == 2) && player.maxUpStep() >= 1.0f) {
                attr.setBaseValue(0.6);
            }
        }
        autoJump(client);

        if (firstRun && autoJumpState != -1) {
            message(player);
            firstRun = false;
        }
    }

    public void processKeyBinds(LocalPlayer player) {
        while (myKey.consumeClick()) {
            if (autoJumpState < 0) {
                autoJumpState = 0;
            } else {
                autoJumpState = (autoJumpState + 1) % 3;
            }
            message(player);
            ConfigHandler.changeConfig();
        }
    }

    private void autoJump(Minecraft client) {
        OptionInstance<Boolean> option = client.options.autoJump();
        boolean enabled = option.get();
        if (autoJumpState >= 0 && autoJumpState < 2 && enabled) {
            option.set(false);
        } else if (autoJumpState == 2 && !enabled) {
            option.set(true);
        }
    }

    private void message(LocalPlayer player) {
        MutableComponent msg = Component.empty()
                .append(Component.literal("[").withStyle(ChatFormatting.DARK_AQUA))
                .append(Component.literal("StepUp").withStyle(ChatFormatting.YELLOW))
                .append(Component.literal("] ").withStyle(ChatFormatting.DARK_AQUA));

        if (autoJumpState == 0) {
            msg.append(Component.translatable("mod.stepup.enabled").withStyle(ChatFormatting.GREEN));
        } else if (autoJumpState == 1) {
            msg.append(Component.translatable("mod.stepup.disabled").withStyle(ChatFormatting.RED));
        } else if (autoJumpState == 2) {
            msg.append(Component.translatable("mod.stepup.minecraft")
                    .append(" ")
                    .append(Component.translatable("mod.stepup.autojump"))
                    .append(" ")
                    .append(Component.translatable("mod.stepup.enabled"))
                    .withStyle(ChatFormatting.GREEN));
        }
        player.sendSystemMessage(msg);
    }
}