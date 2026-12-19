package com.ddworldmapintegration.client;

/**
 * Contexto do renderizador de tooltip; guarda a posição da câmera do mapa para que o elemento
 * auxiliar fique no centro da tela (sem deslocamento), embora nada seja desenhado por ele.
 */
public final class DungeonTooltipContext {
    public double cameraX;
    public double cameraZ;
}
