package com.ddworldmapintegration.client;

import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

/**
 * Formatação compartilhada da linha de dificuldade usada pela tooltip sob o cursor.
 *
 * <p>O estado do antigo indicador permanente junto ao marcador do jogador foi removido na 1.1.1;
 * permanece apenas a construção do texto traduzido (tipo + nível).</p>
 */
public final class ClientDifficultyState {
    private ClientDifficultyState() {
    }

    /**
     * Monta a linha traduzida no formato {@code <tipo> — nível <nível>} (ou {@code level} em
     * inglês).
     */
    public static Component buildDifficultyLine(String typeName, String translationKey, int level) {
        Component typeLabel = resolveTypeLabel(translationKey, typeName);
        return Component.translatable("gui.ddworldmapintegration.difficulty", typeLabel, Integer.toString(level));
    }

    /**
     * Usa a tradução do tipo do Dungeon Difficulty (via chave fornecida por
     * {@code Difficulty.typeTranslationKey()}) quando ela existe no idioma do cliente; caso
     * contrário, gera um nome legível a partir de {@code difficulty.type().name}.
     */
    private static Component resolveTypeLabel(String translationKey, String typeName) {
        if (translationKey != null && !translationKey.isEmpty() && I18n.exists(translationKey)) {
            return Component.translatable(translationKey);
        }
        return Component.literal(humanize(typeName));
    }

    static String humanize(String raw) {
        if (raw == null || raw.isBlank()) {
            return "?";
        }
        String[] words = raw.replace('_', ' ').replace('-', ' ').trim().split("\\s+");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) {
                continue;
            }
            if (result.length() > 0) {
                result.append(' ');
            }
            result.append(Character.toUpperCase(word.charAt(0)));
            if (word.length() > 1) {
                result.append(word.substring(1));
            }
        }
        return result.toString();
    }
}
