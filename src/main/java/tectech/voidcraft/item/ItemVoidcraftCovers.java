package tectech.voidcraft.item;

import static net.minecraft.util.StatCollector.translateToLocal;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraftforge.fluids.Fluid;

import com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import tectech.TecTech;
import tectech.voidcraft.VoidcraftTextures;
import tectech.voidcraft.ship.VoidcraftCoverComponent;
import tectech.voidcraft.ship.VoidcraftEngineType;
import tectech.voidcraft.ship.VoidcraftFuel;

/**
 * Each Voidcraft cover part is a subtype of {@link VoidcraftCoverComponent}.
 *
 * <p>
 * A cover is mounted by sneaking and right-clicking a face of a Voidcraft hull block. The cover is removed with a
 * crowbar. Cover stats are added to the ship. Thruster nozzle thrust is applied when the cover is mounted on the REAR
 * face of the ship.
 *
 * <p>
 * Dedicated art is registered through {@code tectech:iconsets/VC_COVER_*}. The mounted cover face and the in-flight
 * model use the same icons.
 */
public final class ItemVoidcraftCovers extends Item {

    public static ItemVoidcraftCovers INSTANCE;
    private static IIcon[] icons;

    private ItemVoidcraftCovers() {
        setHasSubtypes(true);
        setUnlocalizedName("tt.voidcraft_cover");
        setCreativeTab(TecTech.creativeTabTecTech);
    }

    /** A single cover stack is created for recipes and tests. */
    public static ItemStack stack(VoidcraftCoverComponent cover) {
        return new ItemStack(INSTANCE, 1, cover.getId());
    }

    /** The cover part is returned for a damage value, or null is returned for an invalid value. */
    public static VoidcraftCoverComponent byDamage(int damage) {
        if (damage < 0 || damage >= VoidcraftCoverComponent.ALL.length) {
            return null;
        }
        return VoidcraftCoverComponent.ALL[damage];
    }

    @Override
    public void addInformation(ItemStack aStack, EntityPlayer ep, List<String> aList, boolean boo) {
        VoidcraftCoverComponent cover = byDamage(getDamage(aStack));
        aList.add(EnumChatFormatting.BLUE + translateToLocal("tt.voidcraft_cover.mount_hint"));
        if (cover == null) {
            return;
        }
        if (cover.getMass() > 0) {
            aList.add(
                EnumChatFormatting.GRAY + translateToLocalFormatted(
                    "tt.voidcraft.item.stat.mass",
                    NumberFormatUtil.formatNumber(cover.getMass())));
        }
        if (cover.getThrust() > 0) {
            aList.add(
                EnumChatFormatting.GRAY + translateToLocalFormatted(
                    "tt.voidcraft.item.stat.thrust",
                    NumberFormatUtil.formatNumber(cover.getThrust())));
        }
        if (cover.getCargoSlots() > 0) {
            aList.add(
                EnumChatFormatting.GRAY + translateToLocalFormatted(
                    "tt.voidcraft.item.stat.cargo",
                    NumberFormatUtil.formatNumber(cover.getCargoSlots())));
        }
        if (cover.getMiningPower() > 0) {
            aList.add(
                EnumChatFormatting.GRAY + translateToLocalFormatted(
                    "tt.voidcraft.item.stat.mining",
                    NumberFormatUtil.formatNumber(cover.getMiningPower())));
        }
        if (cover.getScanPower() > 0) {
            aList.add(
                EnumChatFormatting.GRAY + translateToLocalFormatted(
                    "tt.voidcraft.item.stat.scan",
                    NumberFormatUtil.formatNumber(cover.getScanPower())));
        }
        if (cover.getConstructionPower() > 0) {
            aList.add(
                EnumChatFormatting.GRAY + translateToLocalFormatted(
                    "tt.voidcraft.item.stat.construction",
                    NumberFormatUtil.formatNumber(cover.getConstructionPower())));
        }
        if (cover.getStarlifterPower() > 0) {
            aList.add(
                EnumChatFormatting.GRAY + translateToLocalFormatted(
                    "tt.voidcraft.item.stat.starlifter",
                    NumberFormatUtil.formatNumber(cover.getStarlifterPower())));
        }
        if (cover.getLogisticsPower() > 0) {
            aList.add(
                EnumChatFormatting.GRAY + translateToLocalFormatted(
                    "tt.voidcraft.item.stat.logistics",
                    NumberFormatUtil.formatNumber(cover.getLogisticsPower())));
        }
        if (cover.getEnergyBuffer() > 0) {
            aList.add(
                EnumChatFormatting.GRAY + translateToLocalFormatted(
                    "tt.voidcraft.item.stat.buffer",
                    NumberFormatUtil.formatNumber(cover.getEnergyBuffer())));
        }
        if (cover.getEnergyGen() > 0) {
            aList.add(
                EnumChatFormatting.GRAY + translateToLocalFormatted(
                    "tt.voidcraft.item.stat.gen",
                    NumberFormatUtil.formatNumber(cover.getEnergyGen())));
            switch (cover.getPowerSource()) {
                case STARLIGHT:
                    aList.add(EnumChatFormatting.YELLOW + translateToLocal("tt.voidcraft_cover.gen.starlight"));
                    break;
                case DYSON:
                    aList.add(EnumChatFormatting.YELLOW + translateToLocal("tt.voidcraft_cover.gen.dyson"));
                    break;
                case REMNANT:
                    aList.add(EnumChatFormatting.YELLOW + translateToLocal("tt.voidcraft_cover.gen.remnant"));
                    break;
                default:
                    break;
            }
        }
        if (cover.getEnergyDraw() > 0) {
            aList.add(
                EnumChatFormatting.GRAY + translateToLocalFormatted(
                    "tt.voidcraft.item.stat.draw",
                    NumberFormatUtil.formatNumber(cover.getEnergyDraw())));
        }
        if (cover.getFuelCapacity() > 0) {
            aList.add(
                EnumChatFormatting.GRAY + translateToLocalFormatted(
                    "tt.voidcraft_cover.fuel_tank",
                    NumberFormatUtil.formatFluid(cover.getFuelCapacity()) + " " + NumberFormatUtil.getFluidUnit()));
        }
        if (cover.isEngine()) {
            VoidcraftEngineType family = cover.getEngineType();
            if (cover.getTravelEnergyPerTick() > 0) {
                aList.add(
                    EnumChatFormatting.GRAY + translateToLocalFormatted(
                        "tt.voidcraft_cover.travel_draw",
                        NumberFormatUtil.formatNumber(cover.getTravelEnergyPerTick())));
            }
            if (family.requiresFuel()) {
                Fluid fuel = VoidcraftFuel.engineFuel(family);
                if (fuel != null) {
                    aList.add(
                        EnumChatFormatting.GRAY + translateToLocalFormatted(
                            "tt.voidcraft_cover.engine_fuel",
                            NumberFormatUtil.formatFluid(cover.getTravelFuelPerTick()) + " "
                                + NumberFormatUtil.getFluidUnit(),
                            fuel.getLocalizedName()));
                }
            }
            if (family.exhaustLength() > 0) {
                aList.add(
                    EnumChatFormatting.GRAY
                        + translateToLocalFormatted("tt.voidcraft_cover.exhaust", family.exhaustLength()));
            } else {
                aList.add(EnumChatFormatting.GRAY + translateToLocal("tt.voidcraft_cover.no_exhaust"));
            }
            if (family.hullWearPerSecond() > 0) {
                aList.add(
                    EnumChatFormatting.RED
                        + translateToLocalFormatted("tt.voidcraft_cover.hull_wear", family.hullWearPerSecond()));
            }
            if (family.isStarlightDriven()) {
                aList.add(EnumChatFormatting.YELLOW + translateToLocal("tt.voidcraft_cover.starlight_thrust"));
            }
            if (family.isMassIndependent()) {
                aList.add(
                    EnumChatFormatting.YELLOW + translateToLocalFormatted(
                        "tt.voidcraft_cover.mass_independent",
                        String.format(
                            "%.1f",
                            (double) cover.getThrust() / (double) VoidcraftEngineType.FIELD_REFERENCE_MASS)));
            }
        }
        if (cover.isReactor()) {
            Fluid feeFuel = VoidcraftFuel.reactorLaunchFluid(cover);
            if (feeFuel != null) {
                aList.add(
                    EnumChatFormatting.GRAY + translateToLocalFormatted(
                        "tt.voidcraft_cover.launch_fuel",
                        NumberFormatUtil.formatFluid(cover.getLaunchFuel()) + " " + NumberFormatUtil.getFluidUnit(),
                        feeFuel.getLocalizedName()));
            }
        }
        if (cover.getIntegrity() > 0) {
            aList.add(
                EnumChatFormatting.GRAY + translateToLocalFormatted(
                    "tt.voidcraft.item.stat.integrity",
                    NumberFormatUtil.formatNumber(cover.getIntegrity())));
        }
        if (cover.getRepairRate() > 0) {
            aList.add(
                EnumChatFormatting.GRAY + translateToLocalFormatted(
                    "tt.voidcraft.item.stat.repair",
                    NumberFormatUtil.formatNumber(cover.getRepairRate())));
        }
        aList.add(
            EnumChatFormatting.GRAY + translateToLocalFormatted(
                "tt.voidcraft.item.stat.tier",
                VoidcraftTierText.label(cover.getTier()) + EnumChatFormatting.GRAY));
        aList.add(
            EnumChatFormatting.DARK_GRAY + translateToLocalFormatted(
                "tt.voidcraft_cover.frame_needed",
                VoidcraftTierText.label(cover.getVoidcraftTier(), EnumChatFormatting.DARK_GRAY)
                    + EnumChatFormatting.DARK_GRAY));
        if (cover.isEngine()) {
            aList.add(EnumChatFormatting.GOLD + translateToLocal("tt.voidcraft_cover.thrust_direction"));
        }
    }

    @Override
    public String getUnlocalizedName(ItemStack aStack) {
        return getUnlocalizedName() + "." + getDamage(aStack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister iconRegister) {
        icons = new IIcon[VoidcraftCoverComponent.ALL.length];
        for (VoidcraftCoverComponent cover : VoidcraftCoverComponent.ALL) {
            // Dedicated per-cover icon (same art as the mounted face / in-flight model).
            icons[cover.getId()] = iconRegister
                .registerIcon("tectech:iconsets/" + VoidcraftTextures.COVER_ICON_BASE[cover.getId()]);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack aStack, int pass) {
        int damage = getDamage(aStack);
        IIcon icon = icons != null && damage >= 0 && damage < icons.length ? icons[damage] : null;
        return icon != null ? icon : super.getIcon(aStack, pass);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        if (icons != null && damage >= 0 && damage < icons.length && icons[damage] != null) {
            return icons[damage];
        }
        return super.getIconFromDamage(damage);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item aItem, CreativeTabs par2CreativeTabs, List<ItemStack> aList) {
        for (VoidcraftCoverComponent cover : VoidcraftCoverComponent.ALL) {
            aList.add(stack(cover));
        }
    }

    public static void run() {
        INSTANCE = new ItemVoidcraftCovers();
        GameRegistry.registerItem(INSTANCE, INSTANCE.getUnlocalizedName());
    }
}
