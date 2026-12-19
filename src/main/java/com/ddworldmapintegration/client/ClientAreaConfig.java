package com.ddworldmapintegration.client;

import net.minecraft.util.Mth;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Configuração do lado do cliente para a coloração alfa das áreas de dungeon.
 *
 * <p>Arquivo gerado pelo Forge: {@code config/ddworldmapintegration-client.toml}.</p>
 */
public final class ClientAreaConfig {
    public static final double MIN_OPACITY = 0.05;
    public static final double MAX_OPACITY = 0.35;
    public static final double DEFAULT_OPACITY = 0.15;

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue ENABLED;
    public static final ForgeConfigSpec.DoubleValue OPACITY;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("dungeon_coloring");
        ENABLED = builder
                .comment("Alpha feature: color the confirmed Dungeon Difficulty structure areas on Xaero's World Map.",
                        "Disabled by default. Areas are only known for chunks already loaded and confirmed by the server.")
                .define("enabled", false);
        OPACITY = builder
                .comment("Overlay opacity, from 0.05 (5%) to 0.35 (35%). Only used when enabled=true.")
                .defineInRange("opacity", DEFAULT_OPACITY, MIN_OPACITY, MAX_OPACITY);
        builder.pop();
        SPEC = builder.build();
    }

    private ClientAreaConfig() {
    }

    public static boolean isEnabled() {
        try {
            return Boolean.TRUE.equals(ENABLED.get());
        } catch (RuntimeException e) {
            return false;
        }
    }

    public static double getOpacity() {
        try {
            Double value = OPACITY.get();
            if (value == null || !Double.isFinite(value)) {
                return DEFAULT_OPACITY;
            }
            return Mth.clamp(value, MIN_OPACITY, MAX_OPACITY);
        } catch (RuntimeException e) {
            return DEFAULT_OPACITY;
        }
    }

    /**
     * Aplica e salva imediatamente os valores escolhidos na tela de configuração. O renderizador e
     * o controlador de áreas leem {@link #isEnabled()} e {@link #getOpacity()} a cada frame/tick,
     * então a mudança passa a valer sem reiniciar o jogo.
     */
    public static void save(boolean enabled, double opacity) {
        ENABLED.set(Boolean.valueOf(enabled));
        OPACITY.set(Mth.clamp(opacity, MIN_OPACITY, MAX_OPACITY));
        SPEC.save();
    }
}
