package com.ddworldmapintegration.client;

import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Nome exibido para o tipo de estrutura de uma área confirmada.
 *
 * <p>O Minecraft 1.20.1 vanilla não possui chaves de tradução {@code structure.*} em
 * {@code en_us.json}. Seguindo a mesma convenção do {@code LanguageUtil} do Dungeon Difficulty,
 * verifica-se primeiro {@code structure.<namespace>.<path>} (que pode ser fornecido por resource
 * pack/modpack) e, se a chave não existir, usa-se um fallback legível derivado do identificador
 * registrado: {@code minecraft:simple_dungeon} → {@code Simple Dungeon}.</p>
 */
public final class StructureNames {
    private StructureNames() {
    }

    public static Component displayName(String structureId) {
        if (structureId == null || structureId.isEmpty()) {
            return Component.literal("?");
        }
        String translationKey = "structure." + structureId.replace(':', '.');
        if (I18n.exists(translationKey)) {
            return Component.translatable(translationKey);
        }
        return Component.literal(humanize(structureId));
    }

    static String humanize(String structureId) {
        String path = structureId;
        int colon = path.indexOf(':');
        if (colon >= 0 && colon + 1 < path.length()) {
            path = path.substring(colon + 1);
        }
        String[] words = path.replace('_', ' ').replace('-', ' ').replace('/', ' ')
                .replace('.', ' ').trim().split("\\s+");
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
                result.append(word.substring(1).toLowerCase(Locale.ROOT));
            }
        }
        return result.length() == 0 ? "?" : result.toString();
    }
}
