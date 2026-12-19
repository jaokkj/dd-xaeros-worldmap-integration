package com.ddworldmapintegration;

import com.ddworldmapintegration.client.ClientAreaConfig;
import com.ddworldmapintegration.client.ClientSetup;
import com.ddworldmapintegration.client.DungeonColoringConfigScreen;
import com.ddworldmapintegration.network.NetworkHandler;
import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

/**
 * Ponto de entrada do mod "DD &amp; Xaero's World Map Integration".
 *
 * <p>O canal de rede é registrado em ambos os lados. As classes de cliente (que referenciam o
 * Xaero's World Map e APIs de renderização/configuração de cliente) só são carregadas quando o
 * lado físico é o cliente.</p>
 */
@Mod(DdWorldMapIntegrationMod.MODID)
public final class DdWorldMapIntegrationMod {
    public static final String MODID = "ddworldmapintegration";
    public static final Logger LOGGER = LogUtils.getLogger();

    public DdWorldMapIntegrationMod() {
        NetworkHandler.register();

        if (FMLEnvironment.dist == Dist.CLIENT) {
            ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ClientAreaConfig.SPEC,
                    "ddworldmapintegration-client.toml");
            // Botão "Config" na lista de mods do Forge (Forge 47.2.0: ConfigScreenHandler).
            ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                    () -> new ConfigScreenHandler.ConfigScreenFactory(
                            (minecraft, parent) -> new DungeonColoringConfigScreen(parent)));
            ClientSetup.register();
        }
    }
}
