package gregtech.api.util.scanner;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;

/**
 * Passes chat components on as strings, for places that can only sync text, like Nuclear Control panels or a GUI string
 * syncer. The string goes back to a component where it's drawn, so the text is in the reader's language and number
 * format.
 */
public final class SyncedChatText {

    /**
     * Longer than this and the component is sent as formatted text instead, so a huge item NBT can't break the sync.
     */
    private static final int MAX_JSON_LENGTH = 16_000;
    private static final int CACHE_SIZE = 512;

    /** Parsed components by their JSON, so a panel drawn every frame doesn't parse the same lines again. */
    private static final Map<String, IChatComponent> CACHE = new LinkedHashMap<>(64, 0.75f, true) {

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, IChatComponent> eldest) {
            return size() > CACHE_SIZE;
        }
    };

    private SyncedChatText() {}

    /** The component as a string to sync. Read it back with {@link #format}. */
    public static String encode(IChatComponent component) {
        final String json = IChatComponent.Serializer.func_150696_a(component);
        return json.length() <= MAX_JSON_LENGTH ? json : component.getFormattedText();
    }

    /**
     * A string from {@link #encode} as formatted text. Anything that isn't a component, like a line an older version
     * stored as text, comes back as it is.
     */
    public static String format(String encoded) {
        if (encoded == null || encoded.isEmpty()) return "";
        synchronized (CACHE) {
            IChatComponent component = CACHE.get(encoded);
            if (component == null) {
                component = decode(encoded);
                CACHE.put(encoded, component);
            }
            return component.getFormattedText();
        }
    }

    private static IChatComponent decode(String encoded) {
        try {
            final IChatComponent component = IChatComponent.Serializer.func_150699_a(encoded);
            if (component != null) return component;
        } catch (RuntimeException ignored) {}
        return new ChatComponentText(encoded);
    }
}
