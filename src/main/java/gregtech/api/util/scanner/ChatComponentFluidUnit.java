package gregtech.api.util.scanner;

import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

import org.jetbrains.annotations.NotNull;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.gtnewhorizon.gtnhlib.chat.AbstractChatComponentCustom;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;
import com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil;

import gregtech.api.enums.Mods;

/**
 * The fluid unit on its own (L or mB), picked on the reader's client from their own setting. For things measured per
 * unit of fluid, like a fuel's EU/L. Amounts of fluid use {@code ChatComponentFluid}, which adds the unit itself.
 */
public class ChatComponentFluidUnit extends AbstractChatComponentCustom {

    /**
     * A fluid amount with only the number coloured and the unit after it left plain, like a {@code §e%s§r L} lang line.
     * Use {@code ChatComponentFluid} with a style when the unit should take the colour too.
     */
    public static IChatComponent amount(Number amount, EnumChatFormatting colour) {
        return new ChatComponentText("")
            .appendSibling(new ChatComponentNumber(amount).setChatStyle(new ChatStyle().setColor(colour)))
            .appendSibling(new ChatComponentText(" "))
            .appendSibling(new ChatComponentFluidUnit());
    }

    @Override
    public String getUnformattedTextForChat() {
        return NumberFormatUtil.getFluidUnit();
    }

    @Override
    public String getID() {
        return Mods.GregTech.ID + ":ChatComponentFluidUnit";
    }

    @Override
    protected AbstractChatComponentCustom copySelf() {
        return new ChatComponentFluidUnit();
    }

    // Nothing to send, but the payload can't be missing.
    @Override
    public @NotNull JsonElement serialize() {
        return new JsonPrimitive("");
    }

    @Override
    public void deserialize(@NotNull JsonElement jsonElement) {}
}
