package com.nottoomanyitems.stepup;

import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;

public class StepUpConfigScreen extends OptionsSubScreen {
    private static final List<Integer> MODES = List.of(0, 1, 2);
    private static final int BUTTON_WIDTH = 310;
    private static final int BUTTON_HEIGHT = 20;

    public StepUpConfigScreen(Screen parent) {
        super(parent, Minecraft.getInstance().options, Component.literal(Main.MODNAME));
    }

    @Override
    protected void addOptions() {
        CycleButton<Integer> defaultButton = CycleButton.<Integer>builder(
                        mode -> Component.translatable(ConfigHandler.STEPUP_KEYS[mode]),
                        ConfigHandler::getDefaultConfigValue
                )
                .withValues(MODES)
                .create(
                        0, 0, BUTTON_WIDTH, BUTTON_HEIGHT,
                        Component.translatable(ConfigHandler.DEFAULT_KEY),
                        (button, value) -> ConfigHandler.setDefaultConfigValue(value)
                );
        this.list.addBig(defaultButton);

        Tooltip serverTooltip = Tooltip.create(Component.translatable("mod.stepup.config.tt.onthisserver"));
        for (Map.Entry<String, Integer> entry : ConfigHandler.getServerModes().entrySet()) {
            String serverName = entry.getKey();
            int initialMode = entry.getValue();
            CycleButton<Integer> serverButton = CycleButton.<Integer>builder(
                            mode -> Component.translatable(ConfigHandler.STEPUP_KEYS[mode]),
                            initialMode
                    )
                    .withValues(MODES)
                    .withTooltip(value -> serverTooltip)
                    .create(
                            0, 0, BUTTON_WIDTH, BUTTON_HEIGHT,
                            Component.literal(serverName),
                            (button, value) -> ConfigHandler.setServerMode(serverName, value)
                    );
            this.list.addBig(serverButton);
        }
    }

    @Override
    public void removed() {
        ConfigHandler.reloadConfig();
        super.removed();
    }
}
