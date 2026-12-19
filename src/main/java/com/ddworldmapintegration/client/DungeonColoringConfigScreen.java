package com.ddworldmapintegration.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Tela de configuração do cliente acessível pela lista de mods do Forge
 * ({@code ConfigScreenHandler.ConfigScreenFactory}). Os valores só são aplicados/salvos ao clicar
 * em Salvar; Cancelar/ESC descartam as alterações pendentes.
 */
public final class DungeonColoringConfigScreen extends Screen {
    private static final int CONTROL_WIDTH = 200;
    private static final int CONTROL_HEIGHT = 20;

    private final Screen parent;
    private boolean pendingEnabled;
    private double pendingOpacity;

    private Button toggleButton;
    private OpacitySlider opacitySlider;

    public DungeonColoringConfigScreen(Screen parent) {
        super(Component.translatable("gui.ddworldmapintegration.config.title"));
        this.parent = parent;
        this.pendingEnabled = ClientAreaConfig.isEnabled();
        this.pendingOpacity = ClientAreaConfig.getOpacity();
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int controlsY = this.height / 2 - 30;

        this.toggleButton = Button.builder(toggleMessage(), button -> {
            this.pendingEnabled = !this.pendingEnabled;
            button.setMessage(toggleMessage());
        }).bounds(centerX - CONTROL_WIDTH / 2, controlsY, CONTROL_WIDTH, CONTROL_HEIGHT).build();
        this.addRenderableWidget(this.toggleButton);

        this.opacitySlider = new OpacitySlider(centerX - CONTROL_WIDTH / 2, controlsY + 28,
                CONTROL_WIDTH, CONTROL_HEIGHT, this.pendingOpacity);
        this.addRenderableWidget(this.opacitySlider);

        int buttonsY = this.height / 2 + 40;
        this.addRenderableWidget(Button.builder(Component.translatable("gui.ddworldmapintegration.config.save"), button -> {
            ClientAreaConfig.save(this.pendingEnabled, this.pendingOpacity);
            this.onClose();
        }).bounds(centerX - 102, buttonsY, 100, CONTROL_HEIGHT).build());

        this.addRenderableWidget(Button.builder(Component.translatable("gui.ddworldmapintegration.config.cancel"),
                button -> this.onClose()).bounds(centerX + 2, buttonsY, 100, CONTROL_HEIGHT).build());
    }

    private Component toggleMessage() {
        return Component.translatable(this.pendingEnabled
                ? "gui.ddworldmapintegration.config.enabled_on"
                : "gui.ddworldmapintegration.config.enabled_off");
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        int centerX = this.width / 2;
        guiGraphics.drawCenteredString(this.font, this.title, centerX, this.height / 2 - 65, 0xFFFFFF);
        guiGraphics.drawCenteredString(this.font,
                Component.translatable("gui.ddworldmapintegration.config.hint"),
                centerX, this.height / 2 + 72, 0xA0A0A0);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private final class OpacitySlider extends AbstractSliderButton {
        OpacitySlider(int x, int y, int width, int height, double initialOpacity) {
            super(x, y, width, height, Component.empty(), normalize(initialOpacity));
            this.updateMessage();
        }

        @Override
        protected void updateMessage() {
            int percent = (int) Math.round(getOpacity() * 100.0);
            this.setMessage(Component.translatable("gui.ddworldmapintegration.config.opacity", percent + "%"));
        }

        @Override
        protected void applyValue() {
            DungeonColoringConfigScreen.this.pendingOpacity = getOpacity();
        }

        private double getOpacity() {
            double raw = ClientAreaConfig.MIN_OPACITY
                    + this.value * (ClientAreaConfig.MAX_OPACITY - ClientAreaConfig.MIN_OPACITY);
            double rounded = Math.round(raw * 100.0) / 100.0;
            return Mth.clamp(rounded, ClientAreaConfig.MIN_OPACITY, ClientAreaConfig.MAX_OPACITY);
        }

        private static double normalize(double opacity) {
            double clamped = Mth.clamp(opacity, ClientAreaConfig.MIN_OPACITY, ClientAreaConfig.MAX_OPACITY);
            return (clamped - ClientAreaConfig.MIN_OPACITY) / (ClientAreaConfig.MAX_OPACITY - ClientAreaConfig.MIN_OPACITY);
        }
    }
}
