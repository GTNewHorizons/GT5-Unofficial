package gregtech.api.material;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.ruling_0.materiallib.api.TextureSet;

class GTMaterialIconsTest {

    private static final TextureSet OWN = TextureSet.of("gregtech", "OWN");
    private static final TextureSet NONE = TextureSet.of("gregtech", "NONE");
    private static final List<TextureSet> SETS = List.of(OWN, NONE);

    @Test
    void theFirstSetShippingEitherFileDecides() {
        assertEquals("pipeSide", choose(Set.of(OWN.iconPath("pipeSide"), NONE.iconPath("pipeSide_3"))));
        assertEquals("pipeSide_3", choose(Set.of(OWN.iconPath("pipeSide_3"), NONE.iconPath("pipeSide"))));
        assertEquals("pipeSide_3", choose(Set.of(NONE.iconPath("pipeSide"), NONE.iconPath("pipeSide_3"))));
        assertEquals("pipeSide", choose(Set.of()));
    }

    private static String choose(Set<String> shipped) {
        return GTMaterialIcons.firstShipped(SETS, "pipeSide_3", "pipeSide", shipped::contains);
    }
}
