package gregtech.api.items.armor.behaviors;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import org.jetbrains.annotations.NotNull;

import appeng.api.config.Actionable;
import appeng.api.networking.security.BaseActionSource;
import appeng.api.networking.security.PlayerSource;
import appeng.api.storage.IMEMonitor;
import appeng.api.storage.data.IAEItemStack;
import appeng.util.item.AEItemStack;
import gregtech.api.enums.ItemList;
import gregtech.api.items.armor.ArmorContext;
import gregtech.api.items.armor.ArmorHelper;
import gregtech.api.items.armor.ArmorMELink;
import gregtech.api.util.GTUtility;
import gregtech.common.items.behaviors.BehaviourTinCan;

public class AutoFeederBehavior implements IArmorBehavior {

    public static final AutoFeederBehavior INSTANCE = new AutoFeederBehavior();

    private static final int CHECK_INTERVAL = 20;
    private static final double EU_PER_CAN = 100;
    private static final double EU_PER_NETWORK_CAN = 200;
    private static final int NETWORK_RETRY_DELAY = 200;

    private static final Map<EntityPlayer, Long> nextNetworkCanTry = new WeakHashMap<>();
    private static ItemStack tinCan;

    protected AutoFeederBehavior() {}

    @Override
    public BehaviorName getName() {
        return BehaviorName.AutoFeeder;
    }

    @Override
    public void addArmorInformation(@NotNull ArmorContext context, @NotNull List<String> tooltip) {
        if (!ArmorHelper.isShiftPressed()) return;

        boolean linked = ArmorMELink.isLinked(context.getArmorStack());
        tooltip.add(
            linked ? EnumChatFormatting.GREEN + StatCollector.translateToLocal("GT5U.armor.tooltip.me_linked")
                : EnumChatFormatting.GRAY + StatCollector.translateToLocal("GT5U.armor.tooltip.me_not_linked"));
    }

    @Override
    public void onArmorTick(@NotNull ArmorContext context) {
        if (context.isRemote()) return;

        long time = context.getWorld()
            .getTotalWorldTime();
        if (time % CHECK_INTERVAL != 0) return;

        EntityPlayer player = context.getPlayer();
        if (BehaviourTinCan.missingFood(player) <= 0 || !canAfford(context, EU_PER_CAN)) return;

        IMEMonitor<IAEItemStack> network = canAfford(context, EU_PER_NETWORK_CAN)
            ? ArmorMELink.getNetworkInventory(player, context.getArmorStack())
            : null;
        BaseActionSource source = network == null ? null : new PlayerSource(player, null);
        if (network != null && time >= nextNetworkCanTry.getOrDefault(player, 0L)) {
            if (eatCansFromNetwork(context, player, network, source)) return;
            nextNetworkCanTry.put(player, time + NETWORK_RETRY_DELAY);
        }

        ItemStack[] inventory = player.inventory.mainInventory;
        for (int n = 0; n < 36; n++) {
            int slot = (n + 9) % 36;
            if (isTinCan(inventory[slot])) {
                eatCansFromInventory(context, player, slot, network, source);
                return;
            }
        }
    }

    private static boolean canAfford(ArmorContext context, double eu) {
        return context.getArmorState()
            .canDrainEnergy(eu);
    }

    private static int affordableCans(ArmorContext context, int wanted, double euPerCan) {
        int cans = wanted;
        while (cans > 0 && !canAfford(context, cans * euPerCan)) cans--;
        return cans;
    }

    private static void eatCansFromInventory(ArmorContext context, EntityPlayer player, int slot,
        IMEMonitor<IAEItemStack> network, BaseActionSource source) {
        ItemStack[] inventory = player.inventory.mainInventory;
        ItemStack cans = inventory[slot];
        int affordable = affordableCans(
            context,
            Math.min(cans.stackSize, BehaviourTinCan.missingFood(player)),
            EU_PER_CAN);
        int eaten = BehaviourTinCan.feed(player, affordable, false);
        context.drainEnergy(eaten * EU_PER_CAN);
        cans.stackSize -= eaten;
        if (cans.stackSize <= 0) inventory[slot] = null;
        if (eaten <= 0) return;

        ItemStack empties = ItemList.TinCan_Empty.get(eaten);
        if (network != null) returnToNetwork(player, network, source, empties);
        else GTUtility.addItemToPlayerInventory(player, empties);
    }

    private static boolean eatCansFromNetwork(ArmorContext context, EntityPlayer player,
        IMEMonitor<IAEItemStack> network, BaseActionSource source) {
        int wanted = affordableCans(context, BehaviourTinCan.missingFood(player), EU_PER_NETWORK_CAN);
        if (wanted <= 0) return false;

        IAEItemStack request = AEItemStack.create(ItemList.TinCan_Filled.get(wanted));
        IAEItemStack extracted = network.extractItems(request, Actionable.MODULATE, source);
        if (extracted == null || extracted.getStackSize() <= 0) return false;

        int eaten = BehaviourTinCan.feed(player, (int) extracted.getStackSize(), false);
        context.drainEnergy(eaten * EU_PER_NETWORK_CAN);
        returnToNetwork(player, network, source, ItemList.TinCan_Empty.get(eaten));
        return true;
    }

    private static void returnToNetwork(EntityPlayer player, IMEMonitor<IAEItemStack> network, BaseActionSource source,
        ItemStack stack) {
        if (stack == null || stack.stackSize <= 0) return;

        IAEItemStack rejected = network.injectItems(AEItemStack.create(stack), Actionable.MODULATE, source);
        if (rejected != null && rejected.getStackSize() > 0) {
            GTUtility.addItemToPlayerInventory(player, rejected.getItemStack());
        }
    }

    private static boolean isTinCan(ItemStack stack) {
        if (stack == null) return false;
        if (tinCan == null) tinCan = ItemList.TinCan_Filled.get(1);
        return stack.getItem() == tinCan.getItem() && stack.getItemDamage() == tinCan.getItemDamage();
    }
}
