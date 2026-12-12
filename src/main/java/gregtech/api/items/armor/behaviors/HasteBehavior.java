package gregtech.api.items.armor.behaviors;

import java.util.Set;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhlib.keybind.SyncedKeybind;

import gregtech.api.items.armor.ArmorActionManager;
import gregtech.api.items.armor.ArmorContext;

public class HasteBehavior implements IArmorBehavior {

    public static final HasteBehavior INSTANCE = new HasteBehavior();

    private static final double EU_PER_TICK = 4;
    private static final int HASTE_AMPLIFIER = 1;
    private static final int HASTE_DURATION_TICKS = 40;
    private static final int HASTE_REFRESH_TICKS = 20;

    protected HasteBehavior() {}

    @Override
    public BehaviorName getName() {
        return BehaviorName.Haste;
    }

    @Override
    public Set<SyncedKeybind> getListenedKeys(@NotNull ArmorContext context) {
        return ArmorActionManager.getKeybindsForBehavior(getName());
    }

    @Override
    public void onKeyPressed(@NotNull ArmorContext context, SyncedKeybind keyPressed, boolean isDown) {
        if (!isDown) return;

        context.toggleBehavior(BehaviorName.Haste);
    }

    @Override
    public void onArmorTick(@NotNull ArmorContext context) {
        if (context.isRemote()) return;

        EntityPlayer player = context.getPlayer();
        if (context.isBehaviorActive(BehaviorName.Haste) && context.drainEnergy(EU_PER_TICK)) {
            applyHaste(player);
        } else {
            removeArmorHaste(player);
        }
    }

    @Override
    public void onArmorUnequip(@NotNull ArmorContext context) {
        removeArmorHaste(context.getPlayer());
    }

    private static void applyHaste(EntityPlayer player) {
        PotionEffect effect = player.getActivePotionEffect(Potion.digSpeed);
        if (effect != null && (effect.getAmplifier() > HASTE_AMPLIFIER
            || effect.getAmplifier() == HASTE_AMPLIFIER && effect.getDuration() > HASTE_REFRESH_TICKS)) return;
        player.addPotionEffect(new PotionEffect(Potion.digSpeed.id, HASTE_DURATION_TICKS, HASTE_AMPLIFIER, true));
    }

    private static void removeArmorHaste(EntityPlayer player) {
        PotionEffect effect = player.getActivePotionEffect(Potion.digSpeed);
        if (effect != null && effect.getIsAmbient()
            && effect.getAmplifier() == HASTE_AMPLIFIER
            && effect.getDuration() <= HASTE_DURATION_TICKS) {
            player.removePotionEffect(Potion.digSpeed.id);
        }
    }
}
