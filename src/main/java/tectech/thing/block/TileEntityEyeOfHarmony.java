package tectech.thing.block;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;

import gtneioreplugin.plugin.block.ModBlocks;
import tectech.voidcraft.uss.USSStarColor;
import tectech.voidcraft.uss.USSStarRenderType;

public class TileEntityEyeOfHarmony extends TileEntity {

    private static final double EOH_STAR_FIELD_RADIUS = 13;
    private AxisAlignedBB boundingBox;

    @Override
    public double getMaxRenderDistanceSquared() {
        return Double.MAX_VALUE;
    }

    // Prevent culling when block is out of frame so model can remain active.
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        if (boundingBox == null) {
            double x = this.xCoord;
            double y = this.yCoord;
            double z = this.zCoord;
            double radius = Math.max(EOH_STAR_FIELD_RADIUS, Math.ceil(domeRadius));

            boundingBox = AxisAlignedBB
                .getBoundingBox(x - radius, y - radius, z - radius, x + radius + 1, y + radius + 1, z + radius + 1);
        }
        return boundingBox;
    }

    public void setStarSize(double size) {
        this.starSize = size;
    }

    private double starSize = 1;

    /** The opaque ARGB color the star's render core is tinted with (from the star's registered definition). */
    private int starColor = USSStarColor.DEFAULT;

    public int getStarColor() {
        return starColor;
    }

    public void setStarColor(int color) {
        this.starColor = color;
    }

    /**
     * The opaque ARGB color the star's outer halo layers are tinted with (from the star's registered definition. 0 =
     * unset: the renderer falls back to the core color).
     */
    private int starShellColor = 0;

    public int getStarShellColor() {
        return starShellColor;
    }

    public void setStarShellColor(int color) {
        this.starShellColor = color;
    }

    /**
     * Whether the star's shell layers render outside-in as a glow ring beyond the core's rim (the halo treatment: from
     * the star's registered definition. The legacy star and the other classes keep the solid additive shells).
     */
    private boolean starHalo = false;

    public boolean isStarHalo() {
        return starHalo;
    }

    public void setStarHalo(boolean halo) {
        this.starHalo = halo;
    }

    /** The star's custom render treatment ordinal. STANDARD is the unset value. */
    private int starRenderType = USSStarRenderType.STANDARD.ordinal();

    public USSStarRenderType getStarRenderType() {
        return USSStarRenderType.fromOrdinal(starRenderType);
    }

    public void setStarRenderType(USSStarRenderType renderType) {
        this.starRenderType = (renderType == null ? USSStarRenderType.STANDARD : renderType).ordinal();
    }

    private long starLifespanRemaining = -1;

    /** The world tick {@link #starLifespanRemaining} was taken at (0 = not extrapolated). */
    private long starLifespanSyncTime = 0;

    private boolean uss = false;

    public boolean isUss() {
        return uss;
    }

    public void setUss(boolean uss) {
        this.uss = uss;
    }

    public long getStarLifespanRemaining() {
        if (starLifespanRemaining < 0L || starLifespanSyncTime <= 0L || worldObj == null) {
            return starLifespanRemaining;
        }
        long elapsed = Math.max(0L, worldObj.getTotalWorldTime() - starLifespanSyncTime);
        return Math.max(0L, starLifespanRemaining - elapsed);
    }

    public void setStarLifespanRemaining(long remaining) {
        setStarLifespanRemaining(remaining, 0L);
    }

    public void setStarLifespanRemaining(long remaining, long syncTime) {
        this.starLifespanRemaining = remaining;
        this.starLifespanSyncTime = syncTime;
    }

    private float explosionLastProgress = -1f;

    public float getExplosionLastProgress() {
        return explosionLastProgress;
    }

    public void setExplosionLastProgress(float progress) {
        this.explosionLastProgress = progress;
    }

    /**
     * The last world tick this client emitted the explosion's continuous sparks on: the sparks emit at most once per
     * tick (the client-tick emitter, see {@link tectech.client.USSStarFX}). Client-only render state, never synced or
     * written to NBT.
     */
    private long explosionLastSparkTick = -1L;

    public long getExplosionLastSparkTick() {
        return explosionLastSparkTick;
    }

    public void setExplosionLastSparkTick(long tick) {
        this.explosionLastSparkTick = tick;
    }

    /** The Dyson Swarm satellite count and capacity. The client renders a shell at a fill of count/capacity. */
    private long swarmCount = 0;
    private long swarmCapacity = 0;

    public long getSwarmCount() {
        return swarmCount;
    }

    public long getSwarmCapacity() {
        return swarmCapacity;
    }

    public void setDysonSwarm(long count, long capacity) {
        this.swarmCount = Math.max(0L, count);
        this.swarmCapacity = Math.max(0L, capacity);
    }

    private int infraShellType = -1;
    private long infraShellCount = 0;
    private long infraShellCapacity = 0;

    public int getInfraShellType() {
        return infraShellType;
    }

    public long getInfraShellCount() {
        return infraShellCount;
    }

    public long getInfraShellCapacity() {
        return infraShellCapacity;
    }

    public void setInfraShell(int type, long count, long capacity) {
        this.infraShellType = (type >= 0 ? type : -1);
        this.infraShellCount = Math.max(0L, count);
        this.infraShellCapacity = Math.max(0L, capacity);
    }

    private long ussOrbitTime = 0;
    private long ussSyncedWorldTime = 0;

    public long getUssOrbitTime() {
        return ussOrbitTime;
    }

    public long getUssSyncedWorldTime() {
        return ussSyncedWorldTime;
    }

    public void setUssOrbitTime(long orbitTime, long syncedWorldTime) {
        this.ussOrbitTime = orbitTime;
        this.ussSyncedWorldTime = syncedWorldTime;
    }

    private double domeRadius = 12.95;

    public double getDomeRadius() {
        return domeRadius;
    }

    public void setDomeRadius(double radius) {
        this.domeRadius = radius;
        boundingBox = null;
    }

    public static List<Block> selectNRandomElements(Collection<Block> input, long n) {
        if (n > input.size()) {
            throw new IllegalArgumentException("n must be <= collection size");
        }

        List<Block> list = new ArrayList<>(input);
        Collections.shuffle(list);
        return list.subList(0, (int) n);
    }

    public static float generateRandomFloat(float a, float b) {
        Random rand = new Random();
        return rand.nextFloat() * (b - a) + a;
    }

    public long getTier() {
        return tier;
    }

    public void setTier(long tier) {
        this.tier = tier;
    }

    private long tier = 9;

    public double getStarSize() {
        return starSize;
    }

    public static class OrbitingObject {

        public OrbitingObject(Block block, float distance, float rotationSpeed, float orbitSpeed, float xAngle,
            float zAngle, float scale) {
            this.block = block;
            this.distance = distance;
            this.rotationSpeed = rotationSpeed;
            this.orbitSpeed = orbitSpeed;
            this.xAngle = xAngle;
            this.zAngle = zAngle;
            this.scale = scale;
        }

        public final Block block;
        public final float distance;
        public final float rotationSpeed;
        public final float orbitSpeed;
        public final float xAngle;
        public final float zAngle;
        public final float scale;
    }

    public ArrayList<OrbitingObject> getOrbitingObjects() {
        return orbitingObjects;
    }

    private final ArrayList<OrbitingObject> orbitingObjects = new ArrayList<>();

    // --- Explicit planet system (Voidcraft) ---------------------------------------------
    //
    // an explicit planet system matches the miner's cargo on every client. setPlanets() installs the explicit system
    // without changing the legacy lazy path.

    private static final String PLANETS_NBT_TAG = "vc_planets";

    private boolean explicitPlanets = false;

    /** The explicit system as received (kept for the lossless NBT round-trip, even for unresolvable dimension keys). */
    private final List<PlanetSpec> planetSpecs = new ArrayList<>();

    /**
     * PlanetSpec is the serializable description of one planet's texture and orbit parameters.
     *
     * <p>
     * The texture path is relative to the mod texture root. The ring texture path uses the same root and stays empty
     * for planets without a ring.
     */
    public static final class PlanetSpec {

        public PlanetSpec(String texture, float distance, float scale, float orbitSpeed, float rotationSpeed,
            float xAngle, float zAngle) {
            this(texture, distance, scale, orbitSpeed, rotationSpeed, xAngle, zAngle, 0, "");
        }

        public PlanetSpec(String texture, float distance, float scale, float orbitSpeed, float rotationSpeed,
            float xAngle, float zAngle, int color) {
            this(texture, distance, scale, orbitSpeed, rotationSpeed, xAngle, zAngle, color, "");
        }

        public PlanetSpec(String texture, float distance, float scale, float orbitSpeed, float rotationSpeed,
            float xAngle, float zAngle, int color, String ringTexture) {
            this.texture = texture;
            this.distance = distance;
            this.scale = scale;
            this.orbitSpeed = orbitSpeed;
            this.rotationSpeed = rotationSpeed;
            this.xAngle = xAngle;
            this.zAngle = zAngle;
            this.color = color;
            this.ringTexture = ringTexture;
        }

        /** The planet hologram texture path, relative to the mod texture root. */
        public final String texture;
        public final float distance;
        public final float scale;
        public final float orbitSpeed;
        public final float rotationSpeed;
        public final float xAngle;
        public final float zAngle;

        /**
         * Tint (ARGB) for the USS self-contained tinted-sphere fallback render. 0 = unset (white).
         */
        public final int color;

        public final String ringTexture;
    }

    public void setPlanets(List<PlanetSpec> specs) {
        orbitingObjects.clear();
        planetSpecs.clear();
        this.explicitPlanets = false;
        if (specs == null || specs.isEmpty()) {
            return;
        }
        planetSpecs.addAll(specs);
        this.explicitPlanets = true;
    }

    /**
     * @return the explicit system as installed (empty when none: the legacy lazy path applies).
     */
    public List<PlanetSpec> getPlanetSpecs() {
        return planetSpecs;
    }

    /**
     * @return true when an explicit (Voidcraft) planet system is installed.
     */
    public boolean hasExplicitPlanets() {
        return explicitPlanets;
    }

    private static final Set<String> BLACKLISTED_PLANETS = Collections
        .unmodifiableSet(new HashSet<>(Arrays.asList("Tf", "Ow", "ED", "EA", "VA")));
    // Map of strings to blocks
    private static final Map<String, Block> PLANETS = new HashMap<>();

    static {
        // Initialize the map of planet blocks.
        ModBlocks.blocks.forEach((dimString, dimBlock) -> {
            if (!BLACKLISTED_PLANETS.contains(dimString)) {
                PLANETS.put(dimString, dimBlock);
            }
        });
    }

    private static final float MAX_ANGLE = 30;

    // This must be set last.
    public void generateImportantInfo() {
        // An explicit planet system (Voidcraft) wins over the legacy lazy random fill: and never mix the two.
        if (uss || explicitPlanets || !orbitingObjects.isEmpty()) {
            return;
        }

        int index = 1;
        for (Block block : selectNRandomElements(PLANETS.values(), tier + 1)) {

            float xAngle = generateRandomFloat(-MAX_ANGLE, MAX_ANGLE);
            float zAngle = generateRandomFloat(-MAX_ANGLE, MAX_ANGLE);
            index += 1;
            float distance = index + generateRandomFloat(-0.2f, 0.2f);
            float scale = generateRandomFloat(0.2f, 0.9f);
            float rotationSpeed = generateRandomFloat(0.5f, 1.5f);
            float orbitSpeed = generateRandomFloat(0.5f, 1.5f);
            orbitingObjects.add(new OrbitingObject(block, distance, rotationSpeed, orbitSpeed, xAngle, zAngle, scale));
        }
    }

    // Used to track the rotation of the star/planets.
    public float angle;

    private static final String EOH_NBT_TAG = "EOH:";
    private static final String SIZE_NBT_TAG = EOH_NBT_TAG + "size";
    private static final String TIER_NBT_TAG = EOH_NBT_TAG + "tier";
    private static final String DOME_NBT_TAG = EOH_NBT_TAG + "dome";
    private static final String COLOR_NBT_TAG = EOH_NBT_TAG + "color";
    private static final String SHELL_NBT_TAG = EOH_NBT_TAG + "shell";
    private static final String HALO_NBT_TAG = EOH_NBT_TAG + "halo";
    private static final String RENDER_TYPE_NBT_TAG = EOH_NBT_TAG + "render_type";
    private static final String LIFESPAN_NBT_TAG = EOH_NBT_TAG + "lifespan";
    private static final String LIFESPAN_SYNC_NBT_TAG = EOH_NBT_TAG + "lifespan_sync";
    private static final String USS_NBT_TAG = EOH_NBT_TAG + "uss";
    private static final String SWARM_COUNT_NBT_TAG = EOH_NBT_TAG + "swarm_count";
    private static final String SWARM_CAP_NBT_TAG = EOH_NBT_TAG + "swarm_cap";
    private static final String INFRA_SHELL_TYPE_NBT_TAG = EOH_NBT_TAG + "infra_shell_type";
    private static final String INFRA_SHELL_COUNT_NBT_TAG = EOH_NBT_TAG + "infra_shell_count";
    private static final String INFRA_SHELL_CAP_NBT_TAG = EOH_NBT_TAG + "infra_shell_cap";
    private static final String ORBIT_TIME_NBT_TAG = EOH_NBT_TAG + "orbit_time";
    private static final String ORBIT_SYNC_NBT_TAG = EOH_NBT_TAG + "orbit_sync";

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);

        // Save other stats.
        compound.setDouble(SIZE_NBT_TAG, starSize);
        compound.setLong(TIER_NBT_TAG, tier);
        compound.setDouble(DOME_NBT_TAG, domeRadius);
        compound.setInteger(COLOR_NBT_TAG, starColor);
        if (starShellColor != 0) {
            compound.setInteger(SHELL_NBT_TAG, starShellColor);
        }
        if (starHalo) {
            compound.setBoolean(HALO_NBT_TAG, true);
        }
        if (starRenderType != USSStarRenderType.STANDARD.ordinal()) {
            compound.setInteger(RENDER_TYPE_NBT_TAG, starRenderType);
        }
        if (starLifespanRemaining >= 0L) {
            compound.setLong(LIFESPAN_NBT_TAG, starLifespanRemaining);
            if (starLifespanSyncTime > 0L) {
                compound.setLong(LIFESPAN_SYNC_NBT_TAG, starLifespanSyncTime);
            }
        }
        if (uss) {
            compound.setBoolean(USS_NBT_TAG, true);
        }

        if (swarmCapacity > 0) {
            compound.setLong(SWARM_COUNT_NBT_TAG, swarmCount);
            compound.setLong(SWARM_CAP_NBT_TAG, swarmCapacity);
        }

        // the infrastructure shell is persisted for chunk reloads and description packets.
        if (infraShellType >= 0 && infraShellCapacity > 0) {
            compound.setInteger(INFRA_SHELL_TYPE_NBT_TAG, infraShellType);
            compound.setLong(INFRA_SHELL_COUNT_NBT_TAG, infraShellCount);
            compound.setLong(INFRA_SHELL_CAP_NBT_TAG, infraShellCapacity);
        }

        // the virtual orbit clock is persisted for chunk reloads and description packets.
        if (ussOrbitTime > 0) {
            compound.setLong(ORBIT_TIME_NBT_TAG, ussOrbitTime);
            compound.setLong(ORBIT_SYNC_NBT_TAG, ussSyncedWorldTime);
        }

        if (explicitPlanets) {
            NBTTagList list = new NBTTagList();
            for (PlanetSpec spec : planetSpecs) {
                NBTTagCompound tag = new NBTTagCompound();
                tag.setString("tex", spec.texture);
                tag.setFloat("distance", spec.distance);
                tag.setFloat("scale", spec.scale);
                tag.setFloat("orbitSpeed", spec.orbitSpeed);
                tag.setFloat("rotationSpeed", spec.rotationSpeed);
                tag.setFloat("xAngle", spec.xAngle);
                tag.setFloat("zAngle", spec.zAngle);
                if (spec.color != 0) {
                    tag.setInteger("color", spec.color);
                }
                if (spec.ringTexture != null && !spec.ringTexture.isEmpty()) {
                    tag.setString("ring", spec.ringTexture);
                }
                list.appendTag(tag);
            }
            compound.setTag(PLANETS_NBT_TAG, list);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);

        // Load other stats.
        starSize = compound.getDouble(SIZE_NBT_TAG);
        tier = compound.getLong(TIER_NBT_TAG);
        if (compound.hasKey(DOME_NBT_TAG)) {
            domeRadius = compound.getDouble(DOME_NBT_TAG);
        }
        if (compound.hasKey(COLOR_NBT_TAG)) {
            starColor = compound.getInteger(COLOR_NBT_TAG);
        }
        if (compound.hasKey(SHELL_NBT_TAG)) {
            starShellColor = compound.getInteger(SHELL_NBT_TAG);
        }
        if (compound.hasKey(HALO_NBT_TAG)) {
            setStarHalo(compound.getBoolean(HALO_NBT_TAG));
        } else if (starHalo) {
            setStarHalo(false);
        }
        if (compound.hasKey(RENDER_TYPE_NBT_TAG)) {
            setStarRenderType(USSStarRenderType.fromOrdinal(compound.getInteger(RENDER_TYPE_NBT_TAG)));
        } else if (starRenderType != USSStarRenderType.STANDARD.ordinal()) {
            setStarRenderType(USSStarRenderType.STANDARD);
        }
        if (compound.hasKey(LIFESPAN_NBT_TAG)) {
            setStarLifespanRemaining(compound.getLong(LIFESPAN_NBT_TAG), compound.getLong(LIFESPAN_SYNC_NBT_TAG));
        } else if (starLifespanRemaining >= 0L) {
            setStarLifespanRemaining(-1L);
        }
        uss = compound.getBoolean(USS_NBT_TAG);

        if (compound.hasKey(SWARM_CAP_NBT_TAG)) {
            setDysonSwarm(compound.getLong(SWARM_COUNT_NBT_TAG), compound.getLong(SWARM_CAP_NBT_TAG));
        } else if (swarmCapacity > 0) {
            setDysonSwarm(0, 0);
        }

        // legacy or shell-less NBT arrives over the description-packet wire.
        if (compound.hasKey(INFRA_SHELL_CAP_NBT_TAG)) {
            setInfraShell(
                compound.getInteger(INFRA_SHELL_TYPE_NBT_TAG),
                compound.getLong(INFRA_SHELL_COUNT_NBT_TAG),
                compound.getLong(INFRA_SHELL_CAP_NBT_TAG));
        } else if (infraShellType >= 0) {
            setInfraShell(-1, 0, 0);
        }

        // the virtual orbit clock arrives over the description-packet wire.
        if (compound.hasKey(ORBIT_TIME_NBT_TAG)) {
            setUssOrbitTime(compound.getLong(ORBIT_TIME_NBT_TAG), compound.getLong(ORBIT_SYNC_NBT_TAG));
        } else if (ussOrbitTime > 0) {
            setUssOrbitTime(0, 0);
        }

        // a legacy star NBT arrives over the description-packet wire.
        if (compound.hasKey(PLANETS_NBT_TAG)) {
            NBTTagList list = compound.getTagList(PLANETS_NBT_TAG, 10);
            List<PlanetSpec> specs = new ArrayList<>();
            for (int i = 0; i < list.tagCount(); i++) {
                NBTTagCompound tag = list.getCompoundTagAt(i);
                if (tag == null) {
                    continue;
                }
                specs.add(
                    new PlanetSpec(
                        tag.getString("tex"),
                        tag.getFloat("distance"),
                        tag.getFloat("scale"),
                        tag.getFloat("orbitSpeed"),
                        tag.getFloat("rotationSpeed"),
                        tag.getFloat("xAngle"),
                        tag.getFloat("zAngle"),
                        tag.hasKey("color") ? tag.getInteger("color") : 0,
                        tag.hasKey("ring") ? tag.getString("ring") : ""));
            }
            setPlanets(specs);
        } else if (explicitPlanets) {
            setPlanets(null);
        }
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound nbttagcompound = new NBTTagCompound();
        writeToNBT(nbttagcompound);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 1, nbttagcompound);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        readFromNBT(pkt.func_148857_g());
    }

}
