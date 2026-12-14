package io.github.landrcy.finlandia.letterwipe;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Resolves and caches the first uppercase English letter of every Minecraft {@link Block}
 * (ported faithfully from Finley's {@code letterwipe-1.0.1} for Minecraft 26.3).
 */
public final class LetterWipeBlockNames {

    private static final Map<Block, Character> FIRST_LETTER = new IdentityHashMap<>();
    private static final char NONE = '\0';

    private LetterWipeBlockNames() {}

    public static synchronized char firstLetter(Block block) {
        if (block == null) return NONE;
        Character cached = FIRST_LETTER.get(block);
        if (cached != null) {
            return cached;
        }
        String key = block.getDescriptionId();
        Language lang = Language.getInstance();
        String name = lang.has(key) ? lang.getOrDefault(key) : null;
        if (name == null || name.isEmpty()) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            name = id.getPath().replace('_', ' ');
        }
        char result = NONE;
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (Character.isLetter(c)) {
                result = Character.toUpperCase(c);
                break;
            }
            if (!Character.isWhitespace(c)) {
                break;
            }
        }
        FIRST_LETTER.put(block, result);
        return result;
    }

    public static boolean startsWith(Block block, char upperLetter) {
        return firstLetter(block) == upperLetter;
    }

    public static int countStartingWith(char upperLetter) {
        int count = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            if (startsWith(block, upperLetter)) {
                count++;
            }
        }
        return count;
    }
}
