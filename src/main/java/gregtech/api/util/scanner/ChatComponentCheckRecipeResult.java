package gregtech.api.util.scanner;

import net.minecraft.network.PacketBuffer;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhlib.chat.AbstractChatComponentCustom;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.AbstractChatComponentBuffer;

import cpw.mods.fml.common.network.ByteBufUtils;
import gregtech.api.enums.Mods;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;

/**
 * Carries a recipe check result, so its text is built on the reader's client in their own language and number format
 * instead of the server's.
 */
public class ChatComponentCheckRecipeResult extends AbstractChatComponentBuffer<ChatComponentCheckRecipeResult> {

    private CheckRecipeResult result;

    public ChatComponentCheckRecipeResult() {}

    public ChatComponentCheckRecipeResult(@NotNull CheckRecipeResult result) {
        this.result = result;
    }

    @Override
    public String getID() {
        return Mods.GregTech.ID + ":ChatComponentCheckRecipeResult";
    }

    @Override
    protected AbstractChatComponentCustom copySelf() {
        return new ChatComponentCheckRecipeResult(result);
    }

    @Override
    public String getUnformattedTextForChat() {
        return result == null ? "" : result.getDisplayString();
    }

    @Override
    public void encode(PacketBuffer buf) {
        ByteBufUtils.writeUTF8String(buf, result.getID());
        result.encode(buf);
    }

    @Override
    public void decode(PacketBuffer buf) {
        CheckRecipeResult decoded = CheckRecipeResultRegistry.getSampleFromRegistry(ByteBufUtils.readUTF8String(buf))
            .newInstance();
        decoded.decode(buf);
        result = decoded;
    }
}
