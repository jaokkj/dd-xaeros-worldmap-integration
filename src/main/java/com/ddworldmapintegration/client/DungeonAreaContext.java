package com.ddworldmapintegration.client;

/**
 * Contexto do renderizador de áreas: dimensão visualizada, dimensão atual do jogador, fator de
 * conversão de coordenadas entre dimensões e viewport visível em blocos do mapa.
 */
public final class DungeonAreaContext {
    public String dimension = "";
    public String playerDimension = "";
    public double mapDimDiv = 1.0;
    public int viewMinX;
    public int viewMinZ;
    public int viewMaxX;
    public int viewMaxZ;
}
