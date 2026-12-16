package gregtech.api.util.scanner;

import org.jetbrains.annotations.NotNull;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.gtnewhorizon.gtnhlib.chat.AbstractChatComponentCustom;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.AbstractChatComponentNumber;
import com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil;
import com.gtnewhorizon.gtnhlib.util.numberformatting.options.FormatOptions;

import gregtech.api.enums.Mods;

/**
 * A number formatted on the reader's client like {@code ChatComponentNumber}, but in a fixed form: always written out
 * in full, or always in the client's scientific notation. It can also show more decimals.
 */
public class ChatComponentNumberForm extends AbstractChatComponentNumber {

    public enum Form {
        /** Written out in full however big it is. */
        EXACT,
        /** The client's scientific notation from 1 up. */
        SCIENTIFIC,
        /** Like ChatComponentNumber, scientific only for very big numbers. */
        DEFAULT
    }

    private Form form = Form.DEFAULT;
    private int decimals = 2;

    public ChatComponentNumberForm() {}

    public ChatComponentNumberForm(Number number, Form form, int decimals) {
        super(number);
        this.form = form;
        this.decimals = decimals;
    }

    public static ChatComponentNumberForm exact(Number number) {
        return new ChatComponentNumberForm(number, Form.EXACT, 2);
    }

    public static ChatComponentNumberForm scientific(Number number) {
        return new ChatComponentNumberForm(number, Form.SCIENTIFIC, 2);
    }

    @Override
    protected String formatNumber(Number value) {
        FormatOptions options = new FormatOptions().setDecimalPlaces(decimals);
        switch (form) {
            case EXACT -> options.disableExponentialFormatting();
            case SCIENTIFIC -> options.setExponentialThreshold(1);
            default -> {}
        }
        return NumberFormatUtil.formatNumber(value, options);
    }

    @Override
    public String getID() {
        return Mods.GregTech.ID + ":ChatComponentNumberForm";
    }

    @Override
    protected AbstractChatComponentCustom copySelf() {
        return new ChatComponentNumberForm(number, form, decimals);
    }

    @Override
    public @NotNull JsonElement serialize() {
        JsonObject obj = super.serialize().getAsJsonObject();
        obj.addProperty("form", form.name());
        obj.addProperty("decimals", decimals);
        return obj;
    }

    @Override
    public void deserialize(@NotNull JsonElement jsonElement) {
        super.deserialize(jsonElement);
        JsonObject obj = jsonElement.getAsJsonObject();
        try {
            form = Form.valueOf(
                obj.get("form")
                    .getAsString());
        } catch (RuntimeException e) {
            form = Form.DEFAULT;
        }
        decimals = obj.has("decimals") ? obj.get("decimals")
            .getAsInt() : 2;
    }
}
