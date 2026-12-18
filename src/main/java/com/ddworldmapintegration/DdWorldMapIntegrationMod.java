package com.ddworldmapintegration;

import com.ddworldmapintegration.client.ClientSetup;
import com.ddworldmapintegration.network.NetworkHandler;
import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

/**
 * Ponto de entrada do mod "DD &amp; Xaero's World Map Integration".
 *
 * <p>O canal de rede é registrado em ambos os lados. As classes de cliente (que referenciam o
 * Xaero's World Map e APIs de renderização) só são carregadas quando o lado físico é o cliente.</p>
 */
@Mod(DdWorldMapIntegrationMod.MODID)
public final class DdWorldMapIntegrationMod {
    public static final String MODID = "ddworldmapintegration";
    public static final Logger LOGGER = LogUtils.getLogger();

    public DdWorldMapIntegrationMod() {
        NetworkHandler.register();

        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientSetup.register();
        }
    }
}
