package gregtech.api.material;

/// A material's chemical formula, as [MaterialFormulas] displays it.
///
/// @param text the formula text
/// @param localized whether the displayed formula is translated from the material's `.ChemicalFormula` lang key
/// instead of `text`
public record Formula(String text, boolean localized) {

    /// A formula displayed as `text`.
    public static Formula of(String text) {
        return new Formula(text, false);
    }

    /// A formula translated from the material's `.ChemicalFormula` lang key.
    public static Formula localized(String text) {
        return new Formula(text, true);
    }
}
