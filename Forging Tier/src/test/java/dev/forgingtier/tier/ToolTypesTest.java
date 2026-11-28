package dev.forgingtier.tier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ToolTypesTest {
    private final ToolTypes defaults = ToolTypes.parse(ToolTypes.DEFAULTS);

    @Test
    void aliasesMapToTheirKind() {
        assertEquals("pickaxe", defaults.kindOf("pick"));
        assertEquals("greatsword", defaults.kindOf("claymore"));
        assertEquals("sword", defaults.kindOf("sword"));
        assertEquals("unknown_kind", defaults.kindOf("unknown_kind"));
    }

    @Test
    void longerSuffixesAreTriedFirst() {
        List<ToolTypes.Suffix> suffixes = defaults.suffixes();
        int battleAxe = indexOf(suffixes, "battle_axe");
        int axe = indexOf(suffixes, "axe");
        int parrying = indexOf(suffixes, "parrying_dagger");
        int dagger = indexOf(suffixes, "dagger");
        assertTrue(battleAxe < axe && parrying < dagger);
    }

    @Test
    void customEntriesAreTrimmedAndLowercased() {
        ToolTypes types = ToolTypes.parse(List.of(" Hammer | Mallet ", ""));
        assertEquals("hammer", types.kindOf("mallet"));
        assertEquals(2, types.suffixes().size());
    }

    private static int indexOf(List<ToolTypes.Suffix> suffixes, String suffix) {
        for (int i = 0; i < suffixes.size(); i++) if (suffixes.get(i).suffix().equals(suffix)) return i;
        throw new AssertionError(suffix + " missing");
    }
}
