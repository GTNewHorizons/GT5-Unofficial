package gregtech.common.items.armor;

import java.util.function.Predicate;

import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.items.armor.behaviors.BehaviorName;

@SideOnly(Side.CLIENT)
public final class ArmorRenderContext {

    private static boolean displayed;

    private Entity entity;
    private float ticks;
    private float scale;
    private boolean newTick;
    private Predicate<BehaviorName> activeBehaviors = behavior -> false;

    public static void setDisplayed(boolean displayed) {
        ArmorRenderContext.displayed = displayed;
    }

    void update(Entity entity, float ticks, float scale, boolean newTick) {
        this.entity = entity;
        this.ticks = ticks;
        this.scale = scale;
        this.newTick = newTick;
    }

    void setActiveBehaviors(Predicate<BehaviorName> activeBehaviors) {
        this.activeBehaviors = activeBehaviors;
    }

    public boolean isDisplayed() {
        return displayed;
    }

    public Entity entity() {
        return entity;
    }

    public float ticks() {
        return ticks;
    }

    public float scale() {
        return scale;
    }

    public boolean isNewTick() {
        return newTick;
    }

    public boolean isActive(BehaviorName behavior) {
        return activeBehaviors.test(behavior);
    }

    public boolean isFlying() {
        if (!(entity instanceof EntityPlayer player)) return false;
        if (!(entity instanceof EntityOtherPlayerMP)) return player.capabilities.isFlying;
        return !entity.isInWater() && isOffGround() && entity.posY - entity.prevPosY > -0.2;
    }

    public boolean isAirborne() {
        if (entity == null) return false;
        if (isFlying()) return true;
        return isOffGround() && !entity.isInWater();
    }

    private boolean isOffGround() {
        if (!(entity instanceof EntityOtherPlayerMP)) return !entity.onGround;
        AxisAlignedBB below = entity.boundingBox.copy()
            .offset(0, -0.1, 0);
        return entity.worldObj.getCollidingBoundingBoxes(entity, below)
            .isEmpty();
    }
}
