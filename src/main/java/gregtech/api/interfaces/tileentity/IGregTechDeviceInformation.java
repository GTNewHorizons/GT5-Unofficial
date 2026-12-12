package gregtech.api.interfaces.tileentity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;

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
     * Adds the lines shown by scanners, sensor cards and metrics covers.
     * <p>
     * This runs on the server but the lines are read on the client, so anything that depends on the reader's language
     * or number format has to be a chat component, not a string. Use {@link ChatComponentTranslation} for translated
     * text and components such as {@link ChatComponentNumber} for values.
     * <p>
     * A translation's lang string can only use {@code %s} placeholders, and colour codes in it don't reach the values,
     * so colour those in code with {@code setChatStyle(new ChatStyle().setColor(...))}. Give each component its own
     * {@code ChatStyle}, since vanilla rewires a style's parent when the component is used. Args that aren't chat
     * components are shown as plain text.
     */
    default void getInfoData(List<IChatComponent> info) {}

    /** Adds extra lines, which the scanner shows under their own heading. Same rules as {@link #getInfoData}. */
    default void getExtraInfoData(List<IChatComponent> info) {}

    /**
     * Returns a map of key-value pairs containing device information.
     *
     * @return a Map where keys are information categories and values are corresponding details.
     */
    default Map<String, String> getInfoMap() {
        return Collections.emptyMap();
    }

    /** True or False in the reader's language, for use as a translation argument. */
    static IChatComponent trueFalse(boolean value) {
        return new ChatComponentTranslation(value ? "GT5U.generic.true" : "GT5U.generic.false");
    }

    /**
     * Info lines as plain text, translated on the side this is called, so English on a dedicated server. For mods that
     * pass the lines on as text, such as OpenComputers.
     */
    static List<String> toPlainText(List<IChatComponent> lines) {
        final List<String> text = new ArrayList<>(lines.size());
        for (IChatComponent line : lines) {
            text.add(EnumChatFormatting.getTextWithoutFormattingCodes(line.getUnformattedText()));
        }
        return text;
    }
}
