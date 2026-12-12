package gregtech.common.entity;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S27PacketExplosion;
import net.minecraft.util.Vec3;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;
import net.minecraftforge.event.ForgeEventFactory;

/**
 * Primed Industrial Explosives explode with {@link #POWER}, and each block the explosion breaks drops its items with
 * chance {@link #DROP_CHANCE}.
 */
public class EntityIndustrialExplosivesPrimed extends EntityTNTPrimed {

    private static final int FUSE_TICKS = 60;
    private static final float POWER = 5.5F;
    private static final float DROP_CHANCE = 0.9F;

    public EntityIndustrialExplosivesPrimed(World world) {
        super(world);
        fuse = FUSE_TICKS;
    }

    public EntityIndustrialExplosivesPrimed(World world, double x, double y, double z, EntityLivingBase igniter) {
        super(world, x, y, z, igniter);
        fuse = FUSE_TICKS;
    }

    @Override
    public void onUpdate() {
        // `EntityTNTPrimed.onUpdate()` explodes with power 4 on the tick the fuse is 0. Explode on that tick here
        if (fuse > 0) {
            super.onUpdate();
            return;
        }
        setDead();
        if (!worldObj.isRemote) explode();
    }

    private void explode() {
        final double PACKET_RANGE_SQUARED = 64 * 64;
        // `World.newExplosion()` builds a vanilla `Explosion`. Run the server steps of `WorldServer.newExplosion()`
        // with a
        // `HighDropExplosion`
        final Explosion explosion = new HighDropExplosion(worldObj, this, posX, posY, posZ, POWER);
        if (ForgeEventFactory.onExplosionStart(worldObj, explosion)) return;
        explosion.doExplosionA();
        explosion.doExplosionB(false);
        for (Object playerObject : worldObj.playerEntities) {
            final EntityPlayerMP player = (EntityPlayerMP) playerObject;
            if (player.getDistanceSq(posX, posY, posZ) >= PACKET_RANGE_SQUARED) continue;
            final Vec3 knockback = (Vec3) explosion.func_77277_b()
                .get(player);
            player.playerNetServerHandler.sendPacket(
                new S27PacketExplosion(posX, posY, posZ, POWER, explosion.affectedBlockPositions, knockback));
        }
    }

    private static final class HighDropExplosion extends Explosion {

        // `Explosion.worldObj` is private
        private final World world;

        HighDropExplosion(World world, Entity exploder, double x, double y, double z, float power) {
            super(world, exploder, x, y, z, power);
            this.world = world;
        }

        // the server steps of `Explosion.doExplosionB()`, with `DROP_CHANCE` in place of 1 / power. Clients spawn the
        // particles when they receive the `S27PacketExplosion`
        @Override
        public void doExplosionB(boolean spawnParticles) {
            final float pitch = (1.0F + (world.rand.nextFloat() - world.rand.nextFloat()) * 0.2F) * 0.7F;
            world.playSoundEffect(explosionX, explosionY, explosionZ, "random.explode", 4.0F, pitch);
            for (Object positionObject : affectedBlockPositions) {
                final ChunkPosition position = (ChunkPosition) positionObject;
                final int x = position.chunkPosX;
                final int y = position.chunkPosY;
                final int z = position.chunkPosZ;
                final Block block = world.getBlock(x, y, z);
                if (block.getMaterial() == Material.air) continue;

                if (block.canDropFromExplosion(this)) {
                    block.dropBlockAsItemWithChance(world, x, y, z, world.getBlockMetadata(x, y, z), DROP_CHANCE, 0);
                }
                block.onBlockExploded(world, x, y, z, this);
            }
        }
    }
}
