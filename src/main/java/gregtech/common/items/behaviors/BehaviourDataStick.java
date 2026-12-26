package gregtech.common.items.behaviors;

import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.Constants.NBT;

import com.gtnewhorizon.gtnhlib.item.ItemStackNBT;

import gregtech.api.items.MetaBaseItem;
import gregtech.api.util.AssemblyLineUtils;
import gregtech.api.util.GTUtility;
import gregtech.common.tileentities.machines.basic.MTEAdvSeismicProspector;

public class BehaviourDataStick extends BehaviourNone {

    @Override
    public List<String> getAdditionalToolTips(MetaBaseItem aItem, List<String> aList, ItemStack aStack) {
        String tString = GTUtility.ItemNBT.getBookTitle(aStack);
        ItemStack recipeOutput = AssemblyLineUtils.getDataStickOutput(aStack);
        if (recipeOutput != null) {
            aList.add(
                StatCollector.translateToLocalFormatted(
                    "gt.item.tool.data_stick.construction_data",
                    recipeOutput.getDisplayName()));
        } else if (GTUtility.isStringValid(tString)) {
            NBTTagCompound tag = aStack.getTagCompound();
            if (tag != null && (tag.hasKey(MTEAdvSeismicProspector.PROSPECTION_TIER, NBT.TAG_BYTE)
                || tag.hasKey(MTEAdvSeismicProspector.PROSPECTION_BASIC_DATA, NBT.TAG_STRING))) {
                if (MTEAdvSeismicProspector.getRawProspectionDataName()
                    .equals(tString)) {
                    tString = StatCollector.translateToLocal("gt.item.tool.data_stick.prospection_raw");
                } else if ("Analyzed Prospection Data".equals(tString)) {
                    tString = StatCollector.translateToLocal("gt.item.tool.data_stick.prospection_analyzed");
                }
            }
            if (aStack.hasTagCompound() && ("linkedinputbus".equals(
                aStack.getTagCompound()
                    .getString("type"))
                || "linkedinputbus".equals(
                    aStack.getTagCompound()
                        .getString("ggfab.type")))) {
                String channel = aStack.getTagCompound()
                    .getString("channel");
                if (tString.equals("Channel: " + channel)) {
                    tString = StatCollector.translateToLocalFormatted("gt.item.tool.data_stick.channel", channel);
                }
            }
            aList.add(tString);
        }
        tString = GTUtility.ItemNBT.getBookAuthor(aStack);
        if (GTUtility.isStringValid(tString)) {
            if (AssemblyLineUtils.doesDataStickHaveOutput(aStack)
                && AssemblyLineUtils.DEFAULT_DATA_STICK_AUTHOR.equals(tString)) {
                tString = StatCollector.translateToLocal("gt.item.tool.data_stick.recipe_generator");
            }
            aList.add(StatCollector.translateToLocalFormatted("gt.item.tool.data_stick.author", tString));
        }
        short tMapID = GTUtility.ItemNBT.getMapID(aStack);
        if (tMapID >= 0) {
            aList.add(StatCollector.translateToLocalFormatted("gt.item.tool.data_stick.map_id", tMapID));
        }
        tString = GTUtility.ItemNBT.getPunchCardData(aStack);
        if (GTUtility.isStringValid(tString)) {
            aList.add(StatCollector.translateToLocal("gt.item.tool.data_stick.punch_card"));
            int i = 0;
            int j = tString.length();
            for (; i < j; i += 64) {
                aList.add(tString.substring(i, Math.min(i + 64, j)));
            }
        }
        final short sTier = ItemStackNBT.getShort(aStack, "rocket_tier");
        if (sTier > 0 && sTier < 100) {
            aList.add(StatCollector.translateToLocalFormatted("gt.item.tool.data_stick.rocket_tier", sTier));
        } else if (sTier >= 100) {
            switch (sTier) {
                case 100 -> aList.add(StatCollector.translateToLocal("gt.item.tool.data_stick.moonbuggy"));
                case 101 -> aList.add(StatCollector.translateToLocal("gt.item.tool.data_stick.cargo_rocket"));
                case 102 -> aList.add(StatCollector.translateToLocal("gt.item.tool.data_stick.astro_miner"));
            }
        }
        final long lastUpdate = ItemStackNBT.getLong(aStack, "lastUpdate");
        if (lastUpdate != 0) {
            String languageCode = Minecraft.getMinecraft()
                .getLanguageManager()
                .getCurrentLanguage()
                .getLanguageCode();
            Locale locale = Locale.forLanguageTag(languageCode.replace('_', '-'));
            aList.add(
                StatCollector.translateToLocalFormatted(
                    "gt.item.tool.data_stick.last_update",
                    String.format(locale, "%tc", lastUpdate)));
        }
        return aList;
    }
}
