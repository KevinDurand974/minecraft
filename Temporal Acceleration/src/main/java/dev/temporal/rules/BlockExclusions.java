package dev.temporal.rules;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/** Server blacklist syntax, independent of registries; tag membership is resolved live by the caller. */
public final class BlockExclusions {
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9/._-]+");
    private static final Pattern MOD = Pattern.compile("[a-z0-9_.-]+:\\*");
    private final Set<String> blocks = new HashSet<>();
    private final Set<String> mods = new HashSet<>();
    private final Set<String> tags = new HashSet<>();

    public BlockExclusions(List<? extends String> entries) {
        for (String entry : entries) {
            if (!valid(entry)) throw new IllegalArgumentException("Invalid block exclusion: " + entry);
            if (entry.startsWith("#")) tags.add(entry.substring(1));
            else if (entry.endsWith(":*")) mods.add(entry.substring(0, entry.length() - 2));
            else blocks.add(entry);
        }
    }

    public static boolean valid(String entry) {
        return entry != null && (ID.matcher(entry).matches() || MOD.matcher(entry).matches()
                || (entry.startsWith("#") && ID.matcher(entry.substring(1)).matches()));
    }

    public Set<String> tags() { return Set.copyOf(tags); }

    public boolean matches(String blockId, Predicate<String> inTag) {
        if (blocks.contains(blockId)) return true;
        int colon = blockId.indexOf(':');
        if (colon > 0 && mods.contains(blockId.substring(0, colon))) return true;
        for (String tag : tags) if (inTag.test(tag)) return true;
        return false;
    }
}
