package gregtech.api.items.armor.behaviors;

import net.minecraft.item.EnumRarity;
import net.minecraft.util.StatCollector;

/// Represents a category of [IArmorBehavior]. Primarily used to check behavior equality and presence. Behaviors have a
/// separate set of rarities from augments because they're completely decoupled from augments. Any part can provide a
/// behavior, so they need to have their own rarities defined.
public enum BehaviorName {

    NightVision(EnumRarity.common),
    Haste(EnumRarity.uncommon),
    CreativeFlight(EnumRarity.epic),
    InertiaCanceling(EnumRarity.rare),
    OmniMovement(EnumRarity.rare),
    Jetpack(EnumRarity.uncommon),
    JetpackHover(EnumRarity.uncommon),
    FireImmunity(EnumRarity.common),
    StepAssist(EnumRarity.common),
    GogglesOfRevealing(EnumRarity.uncommon),
    HazmatProtection(EnumRarity.common),
    Apiarist(EnumRarity.uncommon),
    SwimSpeed(EnumRarity.common),
    KnockbackResistance(EnumRarity.uncommon),
    SpeedBoost(EnumRarity.common),
    JumpBoost(EnumRarity.common),
    FallProtection(EnumRarity.uncommon),
    InfiniteEnergy(EnumRarity.epic),
    ForceField(EnumRarity.epic),
    WaterBreathing(EnumRarity.uncommon),
    VisDiscount(EnumRarity.uncommon),
    SpaceSuit(EnumRarity.rare),
    MilkInfusion(EnumRarity.uncommon),
    HoloInventory(EnumRarity.uncommon),
    Terrasteel(EnumRarity.uncommon),
    Soulbound(EnumRarity.common),
    AutoFeeder(EnumRarity.uncommon),
    Levitation(EnumRarity.epic),
    Cloak(EnumRarity.uncommon),
    Magnet(EnumRarity.uncommon)
    //
    ;

    private final EnumRarity rarity;

    BehaviorName(EnumRarity rarity) {
        this.rarity = rarity;
    }

    public EnumRarity getRarity() {
        return rarity;
    }

    public boolean hasDisplayName() {
        return StatCollector.canTranslate("GT5U.armor.behavior." + name());
    }

    public String getDisplayName() {
        return "§s" + rarity.rarityColor + StatCollector.translateToLocal("GT5U.armor.behavior." + name()) + "§t";
    }
}
