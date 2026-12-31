/*
 * Copyright (c) 2018-2020 bartimaeusnek Permission is hereby granted, free of charge, to any person obtaining a copy of
 * this software and associated documentation files (the "Software"), to deal in the Software without restriction,
 * including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following
 * conditions: The above copyright notice and this permission notice shall be included in all copies or substantial
 * portions of the Software. THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
 * INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.
 * IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN
 * ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER
 * DEALINGS IN THE SOFTWARE.
 */

package bartworks.common.items;

import java.awt.Color;
import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import bartworks.API.enums.BioCultureEnum;
import bartworks.API.enums.BioDataEnum;
import bartworks.MainMod;
import bartworks.util.BioCulture;
import bartworks.util.BioData;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class ItemLabParts extends SimpleSubItemClass {

    public static final int PETRI_DISH = 0;
    public static final int DNA_FLASK = 1;
    public static final int PLASMID_CELL = 2;
    public static final int PRIMER = 3;

    public ItemLabParts(String[] tex) {
        super(tex);
        this.setCreativeTab(MainMod.BIO_TAB);
    }

    @Override
    public EnumRarity getRarity(ItemStack itemStack) {

        if (itemStack == null || itemStack.getTagCompound() == null) return EnumRarity.common;

        return switch (itemStack.getItemDamage()) {
            case PETRI_DISH -> BioCultureEnum.LOOKUPS_BY_NAME.getOrDefault(
                itemStack.getTagCompound()
                    .getString("Name"),
                BioCultureEnum.NullBioCulture).rarity;
            case DNA_FLASK, PLASMID_CELL, PRIMER -> BioDataEnum.LOOKUPS_BY_NAME.getOrDefault(
                itemStack.getTagCompound()
                    .getString("Name"),
                BioDataEnum.NullBioData).rarity;
            default -> EnumRarity.common;
        };
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int p_82790_2_) {
        if (stack.getItemDamage() == PETRI_DISH && stack.getTagCompound() != null) {
            Color color = BioCultureEnum.LOOKUPS_BY_NAME.getOrDefault(
                stack.getTagCompound()
                    .getString("Name"),
                BioCultureEnum.NullBioCulture).color;
            return color.getRGB();
        }
        return super.getColorFromItemStack(stack, p_82790_2_);
    }

    @Override
    public void addInformation(ItemStack itemStack, EntityPlayer entityPlayer, List<String> list, boolean b) {
        if (itemStack == null) return;

        if (itemStack.getTagCompound() == null) {
            switch (itemStack.getItemDamage()) {
                case PETRI_DISH:
                    list.add(StatCollector.translateToLocal("tooltip.labparts.0.name"));
                    break;
                case DNA_FLASK:
                    list.add(StatCollector.translateToLocal("tooltip.labparts.1.name"));
                    break;
                case PLASMID_CELL:
                    list.add(StatCollector.translateToLocal("tooltip.labparts.2.name"));
                    break;
                case PRIMER:
                    list.add(StatCollector.translateToLocal("tooltip.labparts.9.name"));
                    break;
                default:
                    break;
            }
            super.addInformation(itemStack, entityPlayer, list, b);
            return;
        }

        String name = itemStack.getTagCompound()
            .getString("Name");
        switch (itemStack.getItemDamage()) {
            case PETRI_DISH:
                BioCulture culture = BioCultureEnum.LOOKUPS_BY_NAME
                    .getOrDefault(name, BioCultureEnum.NullBioCulture).bioCulture;
                list.add(
                    StatCollector.translateToLocalFormatted("tooltip.labparts.5.name", culture.getLocalisedName()));
                if (!culture.isBreedable()) {
                    list.add(StatCollector.translateToLocal("tooltip.labparts.6.name"));
                }
                break;
            case DNA_FLASK:
                BioData DNAFlask = BioDataEnum.LOOKUPS_BY_NAME.getOrDefault(name, BioDataEnum.NullBioData)
                    .getBioData();
                list.add(
                    StatCollector.translateToLocalFormatted("tooltip.labparts.7.name", DNAFlask.getLocalisedName()));
                break;
            case PLASMID_CELL:
                BioData plasmidCell = BioDataEnum.LOOKUPS_BY_NAME.getOrDefault(name, BioDataEnum.NullBioData)
                    .getBioData();
                list.add(
                    StatCollector.translateToLocalFormatted("tooltip.labparts.8.name", plasmidCell.getLocalisedName()));
                break;
            case PRIMER:
                BioData primer = BioDataEnum.LOOKUPS_BY_NAME.getOrDefault(name, BioDataEnum.NullBioData)
                    .getBioData();
                list.add(
                    StatCollector.translateToLocalFormatted("tooltip.labparts.10.name", primer.getLocalisedName()));
                break;
            default:
                break;
        }
        super.addInformation(itemStack, entityPlayer, list, b);
    }

    @Override
    public void getSubItems(Item item, CreativeTabs creativeTabs, List<ItemStack> list) {
        list.addAll(BioCultureEnum.getAllPetriDishes());
        super.getSubItems(item, creativeTabs, list);
    }

    @Override
    public String getItemStackDisplayName(ItemStack itemStack) {
        if (itemStack.getTagCompound() != null) {
            String name = itemStack.getTagCompound()
                .getString("Name");
            if (itemStack.getItemDamage() == PETRI_DISH) {
                BioCulture culture = BioCultureEnum.LOOKUPS_BY_NAME
                    .getOrDefault(name, BioCultureEnum.NullBioCulture).bioCulture;
                return StatCollector
                    .translateToLocalFormatted("filled.item.petriDish.name", culture.getLocalisedName());
            }
            if (itemStack.getItemDamage() == DNA_FLASK || itemStack.getItemDamage() == PLASMID_CELL
                || itemStack.getItemDamage() == PRIMER) {
                BioData data = BioDataEnum.LOOKUPS_BY_NAME.getOrDefault(name, BioDataEnum.NullBioData)
                    .getBioData();
                String languageKey = switch (itemStack.getItemDamage()) {
                    case DNA_FLASK -> "filled.item.DNASampleFlask.name";
                    case PLASMID_CELL -> "filled.item.PlasmidCell.name";
                    default -> "filled.item.Primer.name";
                };
                return StatCollector.translateToLocalFormatted(languageKey, data.getLocalisedName());
            }
        }
        return super.getItemStackDisplayName(itemStack);
    }

    @Override
    public String getUnlocalizedName(ItemStack itemStack) {
        if (itemStack.getItemDamage() == 0 && itemStack.getTagCompound() != null)
            return "filled.item." + this.tex[itemStack.getItemDamage()].replace('/', '.');
        return super.getUnlocalizedName(itemStack);
    }
}
