package com.ddworldmapintegration.client;

/**
 * Escala visual de cores por nível de dificuldade da alpha (fácil → difícil).
 *
 * <table>
 *   <tr><th>Nível</th><th>Cor</th></tr>
 *   <tr><td>1</td><td>verde</td></tr>
 *   <tr><td>2</td><td>amarelo</td></tr>
 *   <tr><td>3</td><td>laranja</td></tr>
 *   <tr><td>4</td><td>vermelho</td></tr>
 *   <tr><td>5</td><td>magenta</td></tr>
 *   <tr><td>&ge; 6</td><td>violeta/azul</td></tr>
 * </table>
 *
 * <p>Níveis intermediários são interpolados linearmente entre as âncoras; níveis menores que 1
 * usam a cor do nível 1 e maiores que 6 usam a cor do nível 6.</p>
 */
public final class AreaColorScale {
    /** Âncoras de cor RGB (0..255) para os níveis 1..6. */
    private static final int[][] ANCHORS = {
            {51, 204, 77},    // nível 1: verde
            {230, 217, 51},   // nível 2: amarelo
            {255, 140, 38},   // nível 3: laranja
            {242, 64, 51},    // nível 4: vermelho
            {204, 64, 217},   // nível 5: magenta
            {115, 64, 242}    // nível 6+: violeta/azul
    };

    private AreaColorScale() {
    }

    /** Retorna a cor RGB empacotada (0xRRGGBB) para o nível informado. */
    public static int rgbForLevel(int level) {
        if (level <= 1) {
            return pack(ANCHORS[0]);
        }
        if (level >= ANCHORS.length) {
            return pack(ANCHORS[ANCHORS.length - 1]);
        }
        int lowerLevel = level;
        float fraction = 0.0f;
        return interpolate(ANCHORS[lowerLevel - 1], ANCHORS[lowerLevel], fraction);
    }

    private static int interpolate(int[] a, int[] b, float t) {
        int r = Math.round(a[0] + (b[0] - a[0]) * t);
        int g = Math.round(a[1] + (b[1] - a[1]) * t);
        int bl = Math.round(a[2] + (b[2] - a[2]) * t);
        return (r << 16) | (g << 8) | bl;
    }

    private static int pack(int[] c) {
        return (c[0] << 16) | (c[1] << 8) | c[2];
    }
}
