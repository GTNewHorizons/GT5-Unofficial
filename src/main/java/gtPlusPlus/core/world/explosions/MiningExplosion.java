package gtPlusPlus.core.world.explosions;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.enchantment.EnchantmentProtection;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;
import net.minecraftforge.event.ForgeEventFactory;

import gregtech.api.objects.XSTR;
import gtPlusPlus.core.entity.EntityPrimedMiningExplosive;

public class MiningExplosion extends Explosion {

    private static final double GOLDEN_ANGLE = Math.PI * (3.0D - Math.sqrt(5.0D));
    private static final float AIR_ABSORPTION = 2.0F;
    private static final float SOLID_BASE_ABSORPTION = 2.8F;
    private static final float RESISTANCE_SCALE = 0.3F;
    private static final double RAY_STEP = 0.5D;
    private static final double RAY_JITTER = 0.03D;
    private static final double RAY_DENSITY_MULTIPLIER = 3.0D;
    private static final int DROP_MERGE_CELL_SIZE = 4;

    private final Random explosionRNG = new XSTR();
    private final World worldObj;
    private final Map<EntityPlayer, Vec3> playerKnockbackMap = new HashMap<>();

    public MiningExplosion(final World worldObj, final Entity entityObj, final double x, final double y, final double z,
        final float size) {
        super(worldObj, entityObj, x, y, z, size);
        this.worldObj = worldObj;
        this.exploder = entityObj;
        this.explosionSize = size;
        this.explosionX = x;
        this.explosionY = y;
        this.explosionZ = z;
    }

    /**
     * Does the first part of the explosion (compute affected blocks and damage entities).
     */
    @Override
    public void doExplosionA() {
        if (this.explosionSize <= 0.0F) {
            return;
        }

        final double maxRadius = (this.explosionSize * (1.0D + RAY_JITTER)) / AIR_ABSORPTION;
        final double maxSolidRadius = (this.explosionSize * (1.0D + RAY_JITTER)) / SOLID_BASE_ABSORPTION;
        final int radiusCeil = MathHelper.ceiling_double_int(maxRadius) + 1;
        final int originX = MathHelper.floor_double(this.explosionX);
        final int originY = MathHelper.floor_double(this.explosionY);
        final int originZ = MathHelper.floor_double(this.explosionZ);

        final int minX = originX - radiusCeil;
        final int minY = Math.max(0, originY - radiusCeil);
        final int minZ = originZ - radiusCeil;
        final int maxX = originX + radiusCeil;
        final int maxY = Math.min(255, originY + radiusCeil);
        final int maxZ = originZ + radiusCeil;

        final int sizeX = maxX - minX + 1;
        final int sizeY = maxY - minY + 1;
        final int sizeZ = maxZ - minZ + 1;
        final int totalCells = sizeX * sizeY * sizeZ;

        final ChunkCache chunkCache = new ChunkCache(this.worldObj, minX, minY, minZ, maxX, maxY, maxZ, 0);
        final float[] absorptionCache = new float[totalCells];
        Arrays.fill(absorptionCache, Float.NaN);
        final Block[] blockCache = new Block[totalCells];
        final BitSet destroyed = new BitSet(totalCells);

        final int rayCount = Math.max(
            256,
            MathHelper.ceiling_double_int(4.0D * Math.PI * maxSolidRadius * maxSolidRadius * RAY_DENSITY_MULTIPLIER));
        final int maxSteps = MathHelper.ceiling_double_int(maxRadius / RAY_STEP);

        for (int r = 0; r < rayCount; r++) {
            final double dy = 1.0D - (r / (double) (rayCount - 1)) * 2.0D;
            final double ringRadius = Math.sqrt(Math.max(0.0D, 1.0D - dy * dy));
            final double theta = GOLDEN_ANGLE * r;
            final double dx = Math.cos(theta) * ringRadius;
            final double dz = Math.sin(theta) * ringRadius;

            double rayPower = this.explosionSize
                * (1.0D - RAY_JITTER + this.explosionRNG.nextDouble() * 2.0D * RAY_JITTER);
            double x = this.explosionX;
            double y = this.explosionY;
            double z = this.explosionZ;

            for (int step = 0; step <= maxSteps && rayPower > 0.0D; step++) {
                final int bx = MathHelper.floor_double(x);
                final int by = MathHelper.floor_double(y);
                final int bz = MathHelper.floor_double(z);

                if (bx < minX || bx > maxX || by < minY || by > maxY || bz < minZ || bz > maxZ) {
                    break;
                }

                final int idx = ((by - minY) * sizeZ + (bz - minZ)) * sizeX + (bx - minX);
                float absorption = absorptionCache[idx];
                Block block;
                if (Float.isNaN(absorption)) {
                    block = chunkCache.getBlock(bx, by, bz);
                    blockCache[idx] = block;
                    absorption = computeAbsorption(block, bx, by, bz);
                    absorptionCache[idx] = absorption;
                } else {
                    block = blockCache[idx];
                }

                final double stepCost = absorption * RAY_STEP;
                if (rayPower < stepCost) {
                    break;
                }

                if (block.getMaterial() != Material.air && !destroyed.get(idx)) {
                    if (this.exploder == null
                        || this.exploder.func_145774_a(this, this.worldObj, bx, by, bz, block, (float) rayPower)) {
                        destroyed.set(idx);
                        this.affectedBlockPositions.add(new ChunkPosition(bx, by, bz));
                    }
                }

                rayPower -= stepCost;
                x += dx * RAY_STEP;
                y += dy * RAY_STEP;
                z += dz * RAY_STEP;
            }
        }

        final float damageRadius = (float) (maxRadius * 1.5D);
        final int minEntityX = MathHelper.floor_double(this.explosionX - damageRadius - 1.0D);
        final int maxEntityX = MathHelper.floor_double(this.explosionX + damageRadius + 1.0D);
        final int minEntityY = MathHelper.floor_double(this.explosionY - damageRadius - 1.0D);
        final int maxEntityY = MathHelper.floor_double(this.explosionY + damageRadius + 1.0D);
        final int minEntityZ = MathHelper.floor_double(this.explosionZ - damageRadius - 1.0D);
        final int maxEntityZ = MathHelper.floor_double(this.explosionZ + damageRadius + 1.0D);

        final List<Entity> entities = this.worldObj.getEntitiesWithinAABBExcludingEntity(
            this.exploder,
            AxisAlignedBB.getBoundingBox(minEntityX, minEntityY, minEntityZ, maxEntityX, maxEntityY, maxEntityZ));
        ForgeEventFactory.onExplosionDetonate(this.worldObj, this, entities, damageRadius);
        final Vec3 originVec = Vec3.createVectorHelper(this.explosionX, this.explosionY, this.explosionZ);

        for (final Entity entity : entities) {
            final double normalizedDist = entity.getDistance(this.explosionX, this.explosionY, this.explosionZ)
                / damageRadius;

            if (normalizedDist <= 1.0D) {
                double ex = entity.posX - this.explosionX;
                double ey = (entity.posY + entity.getEyeHeight()) - this.explosionY;
                double ez = entity.posZ - this.explosionZ;
                final double dist = MathHelper.sqrt_double(ex * ex + ey * ey + ez * ez);

                if (dist != 0.0D) {
                    ex /= dist;
                    ey /= dist;
                    ez /= dist;
                    final double exposure = this.worldObj.getBlockDensity(originVec, entity.boundingBox);
                    final double impact = (1.0D - normalizedDist) * exposure;
                    entity.attackEntityFrom(
                        DamageSource.setExplosionSource(this),
                        (int) (((impact * impact + impact) / 2.0D) * 26.0D * this.explosionSize + 1.0D));
                    final double knockback = EnchantmentProtection.func_92092_a(entity, impact);
                    entity.motionX += ex * knockback;
                    entity.motionY += ey * knockback;
                    entity.motionZ += ez * knockback;

                    if (entity instanceof EntityPlayer player) {
                        this.playerKnockbackMap
                            .put(player, Vec3.createVectorHelper(ex * impact, ey * impact, ez * impact));
                    }
                }
            }
        }
    }

    private float computeAbsorption(final Block block, final int x, final int y, final int z) {
        if (block == Blocks.air || block.isAir(this.worldObj, x, y, z)) {
            return AIR_ABSORPTION;
        }
        if (block.getBlockHardness(this.worldObj, x, y, z) < 0.0F) {
            return Float.POSITIVE_INFINITY;
        }
        final float resistance = this.exploder != null
            ? this.exploder.func_145772_a(this, this.worldObj, x, y, z, block)
            : block.getExplosionResistance(
                this.exploder,
                this.worldObj,
                x,
                y,
                z,
                this.explosionX,
                this.explosionY,
                this.explosionZ);
        return SOLID_BASE_ABSORPTION + resistance * RESISTANCE_SCALE;
    }

    /**
     * Does the second part of the explosion (sound, particles, merged drops, block removal).
     */
    @Override
    public void doExplosionB(final boolean spawnParticles) {
        this.worldObj.playSoundEffect(
            this.explosionX,
            this.explosionY,
            this.explosionZ,
            "random.explode",
            4.0F,
            (1.0F + ((this.worldObj.rand.nextFloat() - this.worldObj.rand.nextFloat()) * 0.2F)) * 0.7F);

        if (spawnParticles) {
            final String particle = (this.explosionSize >= 2.0F && this.isSmoking) ? "hugeexplosion" : "largeexplode";
            this.worldObj.spawnParticle(particle, this.explosionX, this.explosionY, this.explosionZ, 1.0D, 0.0D, 0.0D);
        }

        if (this.isSmoking) {
            final boolean shouldDrop = !this.worldObj.isRemote && this.worldObj.getGameRules()
                .getGameRuleBooleanValue("doTileDrops") && !this.worldObj.restoringBlockSnapshots;
            final Map<Long, DropCell> dropCells = shouldDrop ? new LinkedHashMap<>() : null;

            for (final ChunkPosition pos : this.affectedBlockPositions) {
                final int x = pos.chunkPosX;
                final int y = pos.chunkPosY;
                final int z = pos.chunkPosZ;
                final Block block = this.worldObj.getBlock(x, y, z);

                if (block.getMaterial() != Material.air) {
                    if (shouldDrop && block.canDropFromExplosion(this)) {
                        final int meta = this.worldObj.getBlockMetadata(x, y, z);
                        final ArrayList<ItemStack> drops = block.getDrops(this.worldObj, x, y, z, meta, 0);
                        final float chance = ForgeEventFactory
                            .fireBlockHarvesting(drops, this.worldObj, block, x, y, z, meta, 0, 1.0F, false, null);
                        DropCell cell = null;
                        for (final ItemStack stack : drops) {
                            if (stack == null || stack.getItem() == null || stack.stackSize <= 0) {
                                continue;
                            }
                            if (chance >= 1.0F || this.worldObj.rand.nextFloat() <= chance) {
                                if (cell == null) {
                                    final long cellKey = packCellKey(x, z);
                                    cell = dropCells.computeIfAbsent(cellKey, k -> new DropCell(x, y, z));
                                    cell.updateSpawnPosition(x, y, z);
                                }
                                cell.drops.merge(new DropKey(stack), stack.stackSize, Integer::sum);
                            }
                        }
                    }

                    block.onBlockExploded(this.worldObj, x, y, z, this);
                }
            }

            if (dropCells != null && !dropCells.isEmpty()) {
                spawnMergedDrops(dropCells);
            }
        }

        if (this.isFlaming) {
            for (final ChunkPosition pos : this.affectedBlockPositions) {
                final int x = pos.chunkPosX;
                final int y = pos.chunkPosY;
                final int z = pos.chunkPosZ;
                final Block block = this.worldObj.getBlock(x, y, z);
                final Block below = this.worldObj.getBlock(x, y - 1, z);

                if (block.getMaterial() == Material.air && below.func_149730_j() && this.explosionRNG.nextInt(3) == 0) {
                    this.worldObj.setBlock(x, y, z, Blocks.fire);
                }
            }
        }
    }

    private static long packCellKey(final int x, final int z) {
        final int cellX = Math.floorDiv(x, DROP_MERGE_CELL_SIZE);
        final int cellZ = Math.floorDiv(z, DROP_MERGE_CELL_SIZE);
        return (((long) cellX) << 32) | (cellZ & 0xFFFFFFFFL);
    }

    private void spawnMergedDrops(final Map<Long, DropCell> dropCells) {
        for (final DropCell cell : dropCells.values()) {
            for (final Map.Entry<DropKey, Integer> entry : cell.drops.entrySet()) {
                final DropKey key = entry.getKey();
                int remaining = entry.getValue();
                final ItemStack template = key.createStack(1);
                final int maxStack = Math.max(1, template.getMaxStackSize());

                while (remaining > 0) {
                    final int count = Math.min(remaining, maxStack);
                    remaining -= count;
                    final ItemStack dropStack = key.createStack(count);
                    final double sx = cell.spawnX + 0.5D + (this.explosionRNG.nextDouble() - 0.5D) * 0.5D;
                    final double sy = cell.spawnY + 0.5D;
                    final double sz = cell.spawnZ + 0.5D + (this.explosionRNG.nextDouble() - 0.5D) * 0.5D;
                    final EntityItem entityItem = new EntityItem(this.worldObj, sx, sy, sz, dropStack);
                    entityItem.delayBeforeCanPickup = 10;
                    this.worldObj.spawnEntityInWorld(entityItem);
                }
            }
        }
    }

    @Override
    public Map<EntityPlayer, Vec3> func_77277_b() {
        return this.playerKnockbackMap;
    }

    /**
     * Returns either the entity that placed the explosive block, the entity that caused the explosion, or null.
     */
    @Override
    public EntityLivingBase getExplosivePlacedBy() {
        return this.exploder == null ? null
            : (this.exploder instanceof EntityPrimedMiningExplosive
                ? ((EntityPrimedMiningExplosive) this.exploder).getTntPlacedBy()
                : (this.exploder instanceof EntityLivingBase ? (EntityLivingBase) this.exploder : null));
    }

    private static final class DropCell {

        private final Map<DropKey, Integer> drops = new LinkedHashMap<>();
        private int spawnX;
        private int spawnY;
        private int spawnZ;

        private DropCell(final int x, final int y, final int z) {
            this.spawnX = x;
            this.spawnY = y;
            this.spawnZ = z;
        }

        private void updateSpawnPosition(final int x, final int y, final int z) {
            if (y < this.spawnY) {
                this.spawnX = x;
                this.spawnY = y;
                this.spawnZ = z;
            }
        }
    }

    private static final class DropKey {

        private final Item item;
        private final int damage;
        private final NBTTagCompound tag;
        private final int hash;

        private DropKey(final ItemStack stack) {
            this.item = stack.getItem();
            this.damage = stack.getItemDamage();
            this.tag = stack.stackTagCompound != null ? (NBTTagCompound) stack.stackTagCompound.copy() : null;
            this.hash = Objects.hash(this.item, this.damage, this.tag);
        }

        private ItemStack createStack(final int count) {
            final ItemStack stack = new ItemStack(this.item, count, this.damage);
            if (this.tag != null) {
                stack.stackTagCompound = (NBTTagCompound) this.tag.copy();
            }
            return stack;
        }

        @Override
        public boolean equals(final Object obj) {
            if (this == obj) return true;
            if (!(obj instanceof DropKey other)) return false;
            return this.item == other.item && this.damage == other.damage && Objects.equals(this.tag, other.tag);
        }

        @Override
        public int hashCode() {
            return this.hash;
        }
    }
}
