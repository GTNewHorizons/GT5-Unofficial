package tectech.thing.casing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import gregtech.common.blocks.ItemCasings;

class CasingTooltipTest {

    static Stream<Arguments> casings() throws IOException {
        Properties lang = new Properties();
        try (var input = CasingTooltipTest.class.getResourceAsStream("/assets/tectech/lang/en_US.lang")) {
            lang.load(new InputStreamReader(input, StandardCharsets.UTF_8));
        }
        return Stream
            .of(
                variants(lang, ItemCasingsBA0.class, "gt.blockcasingsBA0", "gt.blockcasingsBA0.%d.desc"),
                variants(lang, ItemCasingsTT.class, "gt.blockcasingsTT", "gt.blockcasingsTT.%d.desc"),
                variants(lang, ItemCasingsGodforge.class, "gt.godforgecasing", "tt.godforge.casings.%d.Tooltip"))
            .flatMap(stream -> stream);
    }

    private static Stream<Arguments> variants(Properties lang, Class<? extends ItemCasings> type, String prefix,
        String format) {
        Pattern name = Pattern.compile(Pattern.quote(prefix) + "\\.(\\d+)\\.name");
        return lang.stringPropertyNames()
            .stream()
            .map(name::matcher)
            .filter(m -> m.matches())
            .map(m -> {
                int meta = Integer.parseInt(m.group(1));
                String key = String.format(format, meta);
                if (type == ItemCasingsBA0.class && (meta <= 5 || meta == 9)) key = "gt.blockcasingsBA0.0.desc";
                if (lang.containsKey(key + ".0")) key += ".0";
                return Arguments.of(type, meta, key, lang.getProperty(key));
            });
    }

    @ParameterizedTest(name = "{0} meta {1} uses {2}")
    @MethodSource("casings")
    void namedCasingDisplaysLocalizedTooltip(Class<? extends ItemCasings> type, int meta, String key, String text) {
        assertNotNull(text, key);
        ItemCasings casing = mock(type, CALLS_REAL_METHODS);
        ItemStack stack = mock(ItemStack.class);
        when(stack.getItemDamage()).thenReturn(meta);
        List<String> tooltip = new ArrayList<>();
        String translation = text.replace("%s", "voltage");
        String escaped = translation.replace("\n", "\\n");
        try (var translations = mockStatic(StatCollector.class)) {
            translations.when(() -> StatCollector.canTranslate(key))
                .thenReturn(true);
            translations.when(() -> StatCollector.translateToLocal(key))
                .thenReturn(escaped);
            translations.when(() -> StatCollector.translateToLocalFormatted(eq(key), any()))
                .thenReturn(escaped);
            casing.addInformation(stack, null, tooltip, false);
        }
        assertEquals(
            Arrays.asList(translation.split("\n")),
            tooltip.stream()
                .map(EnumChatFormatting::getTextWithoutFormattingCodes)
                .collect(Collectors.toList()));
    }
}
