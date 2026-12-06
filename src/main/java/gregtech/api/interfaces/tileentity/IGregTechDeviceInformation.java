package gregtech.api.interfaces.tileentity;

import static gregtech.GTLoggers.GT_FML_LOGGER;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.StatCollector;

import org.jetbrains.annotations.NotNull;

import gregtech.api.enums.GTValues;

/**
 * You are allowed to include this File in your Download, as i will not change it.
 */
public interface IGregTechDeviceInformation {

    /**
     * Is this even a TileEntity which allows GregTech Sensor Kits? I need things like this Function for
     * MetaTileEntities, you MUST check this!!! Do not assume that it's a Information returning Device, when it just
     * implements this Interface.
     */
    default boolean isGivingInformation() {
        return false;
    }

    /**
     * Up to 8 Strings can be returned.
     * <p>
     * Each element is either a plain translation key (decoded via {@link #decode}), or a string encoded via
     * {@link #encode} containing a key and substitution arguments separated by {@code \\}.
     * <p>
     * A bare translation key (without calling {@link #encode}) is valid and will be translated directly by
     * {@link #decode}. Use {@link #encode} only when substitution arguments are needed.
     * <p>
     *
     * @deprecated This is the legacy provider. It is only read by the default implementation of
     *             {@link #addInfoDataComp(List)}; if a class overrides {@link #addInfoDataComp(List)} as well, this
     *             override is ignored by scanners/sensor cards.
     *
     * @return an Array of Information Strings.
     */
    @Deprecated
    default String[] getInfoData() {
        return GTValues.emptyStringArray;
    }

    /**
     * @deprecated Legacy provider, only read by the default implementation of {@link #addExtraInfoDataComp(List)}. If a
     *             class overrides {@link #addExtraInfoDataComp(List)} as well, this override is ignored by
     *             scanners/sensor cards.
     */
    @Deprecated
    default void getExtraInfoData(List<String> info) {}

    /**
     * Add additional information to the list.
     * <br>
     * This is the preferred entry point for providing scanner/sensor info: it accepts {@link IChatComponent} directly,
     * so no explicit {@link #encode} is needed. Override this method (and/or {@link #addExtraInfoDataComp(List)}) to
     * migrate away from {@link #getInfoData()}; there is no need to also override {@link #getInfoData()} to return an
     * empty array.
     * <br>
     * The default implementation forwards to {@link #getInfoData()} and converts each entry via {@link #toComponent},
     * so legacy overrides of {@link #getInfoData()} keep working until they are migrated.
     * <p>
     * If a class overrides <b>both</b> this method and {@link #getInfoData()}, only this method is used: scanners and
     * sensor cards call this method directly, so the {@link #getInfoData()} override is ignored (and would be dead
     * code) unless this override explicitly reads it, for example via {@code super.addInfoDataComp(components)}. The
     * two methods are never merged automatically.
     */
    default void addInfoDataComp(List<IChatComponent> components) {
        final String[] data = getInfoData();
        if (data == null) return;
        for (String s : data) components.add(toComponent(s));
    }

    /**
     * Add more extra information.
     * <br>
     * The default implementation forwards to {@link #getExtraInfoData(List)} and converts each entry via
     * {@link #toComponent}, so legacy overrides of {@link #getExtraInfoData(List)} keep working until they are
     * migrated.
     * <p>
     * If a class overrides <b>both</b> this method and {@link #getExtraInfoData(List)}, only this method is used:
     * scanners and sensor cards call this method directly, so the {@link #getExtraInfoData(List)} override is ignored
     * (and would be dead code) unless this override explicitly reads it, for example via
     * {@code super.addExtraInfoDataComp(components)}. The two methods are never merged automatically.
     */
    default void addExtraInfoDataComp(List<IChatComponent> components) {
        final List<String> legacy = new ArrayList<>();
        getExtraInfoData(legacy);
        for (String s : legacy) components.add(toComponent(s));
    }

    /**
     * Returns a map of key-value pairs containing device information.
     *
     * @return a Map where keys are information categories and values are corresponding details.
     */
    default Map<String, String> getInfoMap() {
        return Collections.emptyMap();
    }

    /**
     * Encodes a translation key and its arguments into the wire format used by {@link #getInfoData()}.
     * <p>
     * The result is a single string of the form {@code "key\\arg1\\arg2\\..."} that can be stored in the info-data
     * array and later decoded on the client by {@link #decode}.
     * <p>
     * If no arguments are provided the key is returned as-is, and {@link #decode} will translate it directly.
     */
    static String encode(String key, Object... args) {
        if (args == null || args.length == 0) return key;
        StringBuilder sb = new StringBuilder(key);
        for (Object arg : args) sb.append("\\\\")
            .append(arg);
        return sb.toString();
    }

    /**
     * Marker prepended to an {@link #encode} argument that is itself a translation key. {@link #decode} and
     * {@link #toComponent} resolve such arguments in the reader's language instead of inserting them verbatim, so the
     * substitution is translated client-side rather than in the server locale.
     */
    char TRANSLATABLE_MARKER = '\u0001';

    /**
     * Wraps a translation key so that, when passed as an argument to {@link #encode}, it is translated on decode in the
     * reader's own language rather than inserted as a raw string. Use this for substitution values that are themselves
     * localizable (e.g. fluid or particle names) to keep translation deferred to the client.
     */
    static String translatable(String key) {
        return TRANSLATABLE_MARKER + key;
    }

    /**
     * Converts a string produced by {@link #encode} (or a bare translation key) into an {@link IChatComponent} so
     * the client resolves the translation key in the player's own language.
     * Due to current workaround, the key part must not contain any % or it will be converted away. You should use a
     * lang key instead.
     * <p>
     * Prefer this over {@link #decode} when sending chat messages from the server.
     */
    static IChatComponent toComponent(String encoded) {
        if (encoded == null) return new ChatComponentTranslation("");
        String[] parts = encoded.split("\\\\\\\\");
        parts[0] = parts[0].replace("%", "%%");
        if (parts.length == 1) return new ChatComponentTranslation(parts[0]);
        Object[] args = new Object[parts.length - 1];
        // we have to rely on the native array copy here, as Arrays.copyOfRange(String[],...) results in a String[]
        // and ChatComponentTranslation can't be assigned to a String
        System.arraycopy(parts, 1, args, 0, parts.length - 1);
        for (int i = 0; i < args.length; i++) {
            String arg = (String) args[i];
            if (arg != null && !arg.isEmpty() && arg.charAt(0) == TRANSLATABLE_MARKER) {
                args[i] = new ChatComponentTranslation(arg.substring(1));
            }
        }
        return new ChatComponentTranslation(parts[0], args);
    }

    /**
     * Decodes and translates a string previously produced by {@link #encode} (or a bare translation key).
     * <p>
     * When called on the client side {@link StatCollector} resolves the key in the player's language. When called
     * server-side (e.g. for item tooltips stored in NBT) the server locale is used, but the result is still
     * human-readable rather than a raw encoded string. For server-side chat messages prefer {@link #toComponent}.
     */
    static String decode(String data) {
        if (data == null) return "";
        String[] parts = data.split("\\\\\\\\");
        String translated = StatCollector.translateToLocal(parts[0]);
        if (parts.length == 1) return translated;
        Object[] args = Arrays.copyOfRange(parts, 1, parts.length);
        for (int i = 0; i < args.length; i++) {
            String arg = (String) args[i];
            if (arg != null && !arg.isEmpty() && arg.charAt(0) == TRANSLATABLE_MARKER) {
                args[i] = StatCollector.translateToLocal(arg.substring(1));
            }
        }
        try {
            return String.format(translated, (Object[]) args);
        } catch (Exception e) {
            GT_FML_LOGGER
                .warn("IGregTechDeviceInformation.decode: failed to format key '{}': {}", parts[0], e.getMessage());
            StringBuilder sb = new StringBuilder(translated);
            for (int i = 1; i < parts.length; i++) sb.append(" ")
                .append(parts[i]);
            return sb.toString();
        }
    }

    static String encodeComp(@NotNull IChatComponent component) {
        return IChatComponent.Serializer.func_150696_a(component);
    }

    static String decodeComp(String data) {
        if (data == null) return "";
        try {
            IChatComponent component = IChatComponent.Serializer.func_150699_a(data);
            return component.getFormattedText();
        } catch (Exception e) {
            GT_FML_LOGGER.error("Failed to deserialize chat component for advanced sensor card: {}", e.getMessage());
            GT_FML_LOGGER.error("Serialized chat component: {}", data);
            GT_FML_LOGGER.error("Stack trace: ", e);
            return EnumChatFormatting.RED + "invalid info data";
        }
    }
}
