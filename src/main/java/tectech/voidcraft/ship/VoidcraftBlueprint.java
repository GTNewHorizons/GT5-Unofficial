package tectech.voidcraft.ship;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import tectech.voidcraft.ship.VoidcraftStatBreakdown.Stat;

/**
 * Stores the placed component grid with per-cell facing and per-face covers.
 *
 * <p>
 * Grid index is x + width * (y + height * z).
 *
 * <p>
 * Grid and facing arrays have length width * height * depth. Cover arrays have length cells * 6.
 *
 * <p>
 * Grid value 0 is empty. Other values are component values plus one.
 *
 * <p>
 * Facing value 0 is empty. Other values are ForgeDirection ordinals plus one.
 *
 * <p>
 * Missing facing data uses ForgeDirection DOWN.
 *
 * <p>
 * Cover grid index is cell * 6 + side. Cover value 0 represents an empty face.
 *
 * <p>
 * Cover values are cover ids plus one.
 *
 * <p>
 * The blueprint is the payload stored in {@code ItemVoidcraft}.
 *
 * <p>
 * The controller, frame tiers, and multiblock blocks are placeable full blocks.
 *
 * <p>
 * Other catalog entries are cover-only.
 *
 * <p>
 * A valid ship has one frame hull block and one engine family.
 *
 * <p>
 * All frames have one tier. The maximum cover tier is the frame tier.
 *
 * <p>
 * Frame integrity combines a tier base with per-face bonuses and penalties.
 *
 * <p>
 * Thrust comes from engine covers on the back face with a clear exhaust path.
 *
 * <p>
 * Thrust is the plain sum of unblocked engine cover magnitudes on the back face.
 *
 * <p>
 * Grid +Z is the ship nose. Grid -Z is the assembler side and the back face.
 *
 * <p>
 * The class uses pure Java so stat math can run outside a game world.
 */
public final class VoidcraftBlueprint {

    /** The back face used by engine covers. */
    public static final int BACK_FACE = 2;

    /** Default exhaust clearance for engine families. */
    public static final int EXHAUST_CLEARANCE = 5;

    public final int width;
    public final int height;
    public final int depth;
    /** Stores component values indexed by cell. */
    public final byte[] grid;
    /** Stores per-cell facing values. */
    public final byte[] facingGrid;
    /** Stores per-face cover values. */
    public final byte[] coverGrid;

    private VoidcraftBlueprint(int width, int height, int depth, byte[] grid, byte[] facingGrid, byte[] coverGrid) {
        int cells = width * height * depth;
        this.width = width;
        this.height = height;
        this.depth = depth;
        this.grid = grid;
        this.facingGrid = facingGrid == null ? new byte[cells] : facingGrid;
        this.coverGrid = coverGrid == null ? new byte[cells * 6] : coverGrid;
    }

    /**
     * Creates a blueprint from a raw component grid.
     *
     * @param width  the grid width
     * @param height the grid height
     * @param depth  the grid depth
     * @param grid   component values with length width * height * depth
     * @throws IllegalArgumentException if dimensions or grid length are invalid
     */
    public static VoidcraftBlueprint of(int width, int height, int depth, byte[] grid) {
        return of(width, height, depth, grid, null, null);
    }

    /**
     * Creates a blueprint from raw grids.
     *
     * @param width      the grid width
     * @param height     the grid height
     * @param depth      the grid depth
     * @param grid       the component values
     * @param facingGrid per-cell facing values, or null
     * @param coverGrid  per-face cover values, or null
     * @throws IllegalArgumentException if dimensions, lengths, or values are invalid
     */
    public static VoidcraftBlueprint of(int width, int height, int depth, byte[] grid, byte[] facingGrid,
        byte[] coverGrid) {
        return create(
            width,
            height,
            depth,
            grid,
            facingGrid,
            coverGrid,
            VoidcraftConstants.MAX_DIM_X,
            VoidcraftConstants.MAX_DIM_Y,
            VoidcraftConstants.MAX_DIM_Z);
    }

    /**
     * Creates a Voidbase blueprint from a raw component grid.
     *
     * @param width  the base grid width
     * @param height the base grid height
     * @param depth  the base grid depth
     * @param grid   component values with length width * height * depth
     * @throws IllegalArgumentException if dimensions or grid length are invalid
     */
    public static VoidcraftBlueprint ofBase(int width, int height, int depth, byte[] grid) {
        return ofBase(width, height, depth, grid, null, null);
    }

    /**
     * Creates a Voidbase blueprint from raw grids.
     *
     * @param width      the base grid width
     * @param height     the base grid height
     * @param depth      the base grid depth
     * @param grid       the component values
     * @param facingGrid per-cell facing values, or null
     * @param coverGrid  per-face cover values, or null
     * @throws IllegalArgumentException if dimensions, lengths, or values are invalid
     */
    public static VoidcraftBlueprint ofBase(int width, int height, int depth, byte[] grid, byte[] facingGrid,
        byte[] coverGrid) {
        return create(
            width,
            height,
            depth,
            grid,
            facingGrid,
            coverGrid,
            VoidcraftConstants.MAX_BASE_DIM,
            VoidcraftConstants.MAX_BASE_DIM,
            VoidcraftConstants.MAX_BASE_DIM);
    }

    /**
     * Maps a world-facing cover ordinal to a grid-side ordinal.
     *
     * <p>
     * Grid +Z is the assembler front direction. Cover ordinals use world directions.
     *
     * @param frontX    the assembler front x component
     * @param frontY    the assembler front y component
     * @param frontZ    the assembler front z component
     * @param worldSide the world-facing ForgeDirection ordinal
     * @return the grid-side ordinal
     */
    public static int toGridSide(int frontX, int frontY, int frontZ, int worldSide) {
        final int[] ex, ey;
        if (frontY != 0) {
            ex = new int[] { 1, 0, 0 };
            ey = new int[] { 0, 0, 1 };
        } else if (frontX != 0) {
            ex = new int[] { 0, 1, 0 };
            ey = new int[] { 0, 0, 1 };
        } else {
            ex = new int[] { 1, 0, 0 };
            ey = new int[] { 0, 1, 0 };
        }
        final int[] ez = { frontX, frontY, frontZ };
        final int[] d;
        switch (worldSide) {
            case 0:
                d = new int[] { 0, -1, 0 };
                break;
            case 1:
                d = new int[] { 0, 1, 0 };
                break;
            case 2:
                d = new int[] { 0, 0, -1 };
                break;
            case 3:
                d = new int[] { 0, 0, 1 };
                break;
            case 4:
                d = new int[] { -1, 0, 0 };
                break;
            default:
                d = new int[] { 1, 0, 0 };
                break;
        }
        int gx = d[0] * ex[0] + d[1] * ex[1] + d[2] * ex[2];
        int gy = d[0] * ey[0] + d[1] * ey[1] + d[2] * ey[2];
        int gz = d[0] * ez[0] + d[1] * ez[1] + d[2] * ez[2];
        if (gz != 0) {
            return gz > 0 ? 3 : 2;
        }
        if (gy != 0) {
            return gy > 0 ? 1 : 0;
        }
        return gx > 0 ? 5 : 4;
    }

    private static VoidcraftBlueprint create(int width, int height, int depth, byte[] grid, byte[] facingGrid,
        byte[] coverGrid, int maxW, int maxH, int maxD) {
        if (width < 1 || width > maxW || height < 1 || height > maxH || depth < 1 || depth > maxD) {
            throw new IllegalArgumentException("Grid dimensions out of bounds: " + width + "x" + height + "x" + depth);
        }
        int cells = width * height * depth;
        if (grid == null || grid.length != cells) {
            throw new IllegalArgumentException("Grid length " + (grid == null ? -1 : grid.length) + " != " + cells);
        }
        for (byte b : grid) {
            if (b == 0) {
                continue;
            }
            if (VoidcraftComponent.fromGridValue(b)
                .isEmpty()) {
                throw new IllegalArgumentException("Unknown grid value: " + b);
            }
        }
        if (facingGrid != null && facingGrid.length != cells) {
            throw new IllegalArgumentException("Facing grid length " + facingGrid.length + " != " + cells);
        }
        for (byte b : facingGrid == null ? new byte[0] : facingGrid) {
            if (b == 0) {
                continue;
            }
            if (b < 1 || b > 6) {
                throw new IllegalArgumentException("Unknown facing value: " + b);
            }
        }
        if (coverGrid != null && coverGrid.length != cells * 6) {
            throw new IllegalArgumentException("Cover grid length " + coverGrid.length + " != " + cells * 6);
        }
        for (byte b : coverGrid == null ? new byte[0] : coverGrid) {
            if (b == 0) {
                continue;
            }
            if (VoidcraftCoverComponent.fromGridValue(b)
                .isEmpty()) {
                throw new IllegalArgumentException("Unknown cover grid value: " + b);
            }
        }
        return new VoidcraftBlueprint(
            width,
            height,
            depth,
            grid.clone(),
            facingGrid == null ? null : facingGrid.clone(),
            coverGrid == null ? null : coverGrid.clone());
    }

    public int cellIndex(int x, int y, int z) {
        return x + width * (y + height * z);
    }

    public int coverIndex(int cell, int side) {
        return cell * 6 + side;
    }

    public int facingOf(int cell) {
        byte b = facingGrid[cell];
        return b == 0 ? 0 : b - 1;
    }

    public Optional<VoidcraftCoverComponent> coverOf(int cell, int side) {
        return VoidcraftCoverComponent.fromGridValue(coverGrid[cell * 6 + side]);
    }

    /**
     * Returns a blueprint trimmed to occupied cells.
     *
     * <p>
     * Facing and cover data move with their cells.
     * 
     * @return the trimmed blueprint, or this instance when unchanged
     */
    public VoidcraftBlueprint trim() {
        int minX = width, maxX = -1, minY = height, maxY = -1, minZ = depth, maxZ = -1;
        for (int z = 0; z < depth; z++) {
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    if (grid[x + width * (y + height * z)] != 0) {
                        minX = Math.min(minX, x);
                        maxX = Math.max(maxX, x);
                        minY = Math.min(minY, y);
                        maxY = Math.max(maxY, y);
                        minZ = Math.min(minZ, z);
                        maxZ = Math.max(maxZ, z);
                    }
                }
            }
        }
        if (maxX < 0) {
            return this;
        }
        int tw = maxX - minX + 1, th = maxY - minY + 1, td = maxZ - minZ + 1;
        byte[] trimmed = new byte[tw * th * td];
        byte[] trimmedFacing = new byte[tw * th * td];
        byte[] trimmedCovers = new byte[tw * th * td * 6];
        for (int z = 0; z < td; z++) {
            for (int y = 0; y < th; y++) {
                for (int x = 0; x < tw; x++) {
                    int src = (x + minX) + width * ((y + minY) + height * (z + minZ));
                    int dst = x + tw * (y + th * z);
                    trimmed[dst] = grid[src];
                    trimmedFacing[dst] = facingGrid[src];
                    System.arraycopy(coverGrid, src * 6, trimmedCovers, dst * 6, 6);
                }
            }
        }
        return new VoidcraftBlueprint(tw, th, td, trimmed, trimmedFacing, trimmedCovers);
    }

    public int componentCount() {
        int count = 0;
        for (byte b : grid) {
            if (b != 0) count++;
        }
        for (byte b : coverGrid) {
            if (b != 0) count++;
        }
        return count;
    }

    /**
     * Returns the number of one component in the base grid.
     *
     * @param component the component to count
     * @return the component count
     */
    public int count(VoidcraftComponent component) {
        int count = 0;
        byte target = (byte) component.toGridValue();
        for (byte b : grid) {
            if (b == target) count++;
        }
        return count;
    }

    /**
     * Returns the number of one cover mounted on faces.
     *
     * @param cover the cover to count
     * @return the cover count
     */
    public int countCover(VoidcraftCoverComponent cover) {
        int count = 0;
        byte target = (byte) cover.toGridValue();
        for (byte b : coverGrid) {
            if (b == target) count++;
        }
        return count;
    }

    /**
     * Returns the number of covers in one function family.
     *
     * @param family the component family
     * @return the family cover count
     */
    public int countCoverFamily(VoidcraftComponent family) {
        int count = 0;
        for (byte b : coverGrid) {
            if (b != 0 && VoidcraftCoverComponent.fromGridValue(b)
                .map(c -> c.getFamily() == family)
                .orElse(false)) {
                count++;
            }
        }
        return count;
    }

    /** Returns the repair rate restored per second by mounted repair bays. */
    public long repairRate() {
        long total = 0L;
        for (byte b : coverGrid) {
            if (b != 0) {
                total += VoidcraftCoverComponent.fromGridValue(b)
                    .map(VoidcraftCoverComponent::getRepairRate)
                    .orElse(0L);
            }
        }
        return total;
    }

    /**
     * Returns one stat summed over base-grid components.
     *
     * @param stat the stat getter
     * @return the total
     */
    public long total(java.util.function.ToLongFunction<VoidcraftComponent> stat) {
        long total = 0;
        for (byte b : grid) {
            if (b == 0) continue;
            total += stat.applyAsLong(
                VoidcraftComponent.fromGridValue(b)
                    .orElseThrow());
        }
        return total;
    }

    /**
     * Returns the sum of unblocked engine thrust on the back face.
     *
     * <p>
     * Engines on other faces and blocked exhaust paths add zero thrust.
     */
    public long totalThrust() {
        long total = 0;
        for (int cell = 0; cell < grid.length; cell++) {
            VoidcraftCoverComponent cover = VoidcraftCoverComponent.fromGridValue(coverGrid[cell * 6 + BACK_FACE])
                .orElse(null);
            if (cover != null && cover.isEngine() && !isExhaustBlocked(cell, cover)) {
                total += cover.getThrust();
            }
        }
        return total;
    }

    /**
     * Returns whether a Voidcraft block blocks the exhaust path.
     *
     * <p>
     * The required exhaust cells are determined by the engine family exhaust length.
     */
    private boolean isExhaustBlocked(int cell, VoidcraftCoverComponent thruster) {
        int x = cell % width;
        int y = (cell / width) % height;
        int z = cell / (width * height);
        int length = thruster == null ? EXHAUST_CLEARANCE
            : thruster.getEngineType()
                .exhaustLength();
        for (int dz = 1; dz <= length; dz++) {
            int z2 = z - dz;
            if (z2 < 0) {
                break;
            }
            if (grid[x + width * (y + height * z2)] != 0) {
                return true;
            }
        }
        return false;
    }

    private int neighborCell(int cell, int side) {
        int x = cell % width;
        int y = (cell / width) % height;
        int z = cell / (width * height);
        int nx = x + (side == 4 ? -1 : side == 5 ? 1 : 0);
        int ny = y + (side == 0 ? -1 : side == 1 ? 1 : 0);
        int nz = z + (side == 2 ? -1 : side == 3 ? 1 : 0);
        if (nx < 0 || nx >= width || ny < 0 || ny >= height || nz < 0 || nz >= depth) {
            return -1;
        }
        return nx + width * (ny + height * nz);
    }

    private int frameTierInUse() {
        for (VoidcraftComponent frame : new VoidcraftComponent[] { VoidcraftComponent.FRAME, VoidcraftComponent.FRAME_2,
            VoidcraftComponent.FRAME_3 }) {
            if (count(frame) > 0) {
                return frame.getTier();
            }
        }
        return 0;
    }

    /** Returns the number of frame blocks in the base grid. */
    public int countFrames() {
        int count = 0;
        for (byte b : grid) {
            if (b != 0 && VoidcraftComponent.fromGridValue(b)
                .orElseThrow()
                .isFrame()) {
                count++;
            }
        }
        return count;
    }

    /**
     * Returns stats computed from component and cover grids.
     *
     * <p>
     * Thrust sums unblocked engine covers on {@link #BACK_FACE}.
     *
     * <p>
     * Frame integrity adds a tier base and per-face terms.
     *
     * <p>
     * Facing a frame adds {@code FRAME_FACE_INTEGRITY_BONUS}.
     *
     * <p>
     * Facing air subtracts {@code FRAME_FACE_INTEGRITY_PENALTY}.
     *
     * <p>
     * Controller and multiblock faces use the flat component term.
     *
     * <p>
     * Fuel capacity sums Fuel Storage covers. Engine type and thruster count describe mounted engines.
     */
    public VoidcraftStats computeStats() {
        return computeStats(null);
    }

    /**
     * Returns stats with a contribution breakdown.
     *
     * @param breakdown the contribution receiver, or null
     * @return the computed stats
     */
    public VoidcraftStats computeStats(VoidcraftStatBreakdown breakdown) {
        final VoidcraftStatBreakdown bd = breakdown == null ? new VoidcraftStatBreakdown() : breakdown;
        long mass = 0, cargoSlots = 0, miningPower = 0, scanPower = 0, constructionPower = 0, starlifterPower = 0,
            logisticsPower = 0, energyBuffer = 0, energyDraw = 0, energyGen = 0, integrity = 0;
        long starlightGen = 0, dysonGen = 0, remnantGen = 0;
        long thrust = 0;
        long fuelCapacity = 0, thrusterCount = 0;
        int engineType = VoidcraftEngineType.NONE.id();
        boolean engineTypeSet = false;

        for (int cell = 0; cell < grid.length; cell++) {
            if (grid[cell] != 0) {
                VoidcraftComponent component = VoidcraftComponent.fromGridValue(grid[cell])
                    .orElseThrow();
                String source = VoidcraftStatBreakdown.component(component);
                bd.add(Stat.MASS, source, component.getMass());
                bd.add(Stat.CARGO, source, component.getCargoSlots());
                bd.add(Stat.MINING, source, component.getMiningPower());
                bd.add(Stat.SCAN, source, component.getScanPower());
                bd.add(Stat.CONSTRUCTION, source, component.getConstructionPower());
                bd.add(Stat.STARLIFTER, source, component.getStarlifterPower());
                bd.add(Stat.LOGISTICS, source, component.getLogisticsPower());
                bd.add(Stat.ENERGY_BUFFER, source, component.getEnergyBuffer());
                bd.add(Stat.ENERGY_DRAW, source, component.getEnergyDraw());
                bd.add(Stat.ENERGY_GEN, source, component.getEnergyGen());
                bd.add(Stat.INTEGRITY, source, component.getIntegrity());
                mass += component.getMass();
                cargoSlots += component.getCargoSlots();
                miningPower += component.getMiningPower();
                scanPower += component.getScanPower();
                constructionPower += component.getConstructionPower();
                starlifterPower += component.getStarlifterPower();
                logisticsPower += component.getLogisticsPower();
                energyBuffer += component.getEnergyBuffer();
                energyDraw += component.getEnergyDraw();
                energyGen += component.getEnergyGen();
                if (component.isFrame()) {
                    integrity += component.getIntegrity();
                    for (int side = 0; side < 6; side++) {
                        int neighbour = neighborCell(cell, side);
                        if (neighbour < 0 || grid[neighbour] == 0) {
                            integrity -= VoidcraftConstants.FRAME_FACE_INTEGRITY_PENALTY;
                            bd.add(
                                Stat.INTEGRITY,
                                VoidcraftStatBreakdown.FRAME_EXPOSED,
                                -VoidcraftConstants.FRAME_FACE_INTEGRITY_PENALTY);
                        } else if (VoidcraftComponent.fromGridValue(grid[neighbour])
                            .orElseThrow()
                            .isFrame()) {
                                integrity += VoidcraftConstants.FRAME_FACE_INTEGRITY_BONUS;
                                bd.add(
                                    Stat.INTEGRITY,
                                    VoidcraftStatBreakdown.FRAME_JOINED,
                                    VoidcraftConstants.FRAME_FACE_INTEGRITY_BONUS);
                            }
                    }
                } else {
                    integrity += component.getIntegrity();
                }
            }
            for (int side = 0; side < 6; side++) {
                int value = coverGrid[cell * 6 + side];
                if (value == 0) {
                    continue;
                }
                VoidcraftCoverComponent cover = VoidcraftCoverComponent.fromGridValue(value)
                    .orElseThrow();
                String source = VoidcraftStatBreakdown.cover(cover);
                bd.add(Stat.MASS, source, cover.getMass());
                bd.add(Stat.CARGO, source, cover.getCargoSlots());
                bd.add(Stat.MINING, source, cover.getMiningPower());
                bd.add(Stat.SCAN, source, cover.getScanPower());
                bd.add(Stat.CONSTRUCTION, source, cover.getConstructionPower());
                bd.add(Stat.STARLIFTER, source, cover.getStarlifterPower());
                bd.add(Stat.LOGISTICS, source, cover.getLogisticsPower());
                bd.add(Stat.ENERGY_BUFFER, source, cover.getEnergyBuffer());
                bd.add(Stat.ENERGY_DRAW, source, cover.getEnergyDraw());
                bd.add(Stat.INTEGRITY, source, cover.getIntegrity());
                bd.add(Stat.FUEL_CAPACITY, source, cover.getFuelCapacity());
                bd.add(Stat.REPAIR, source, cover.getRepairRate());
                bd.add(switch (cover.getPowerSource()) {
                    case STARLIGHT -> Stat.STARLIGHT_GEN;
                    case DYSON -> Stat.DYSON_GEN;
                    case REMNANT -> Stat.REMNANT_GEN;
                    default -> Stat.ENERGY_GEN;
                }, source, cover.getEnergyGen());
                mass += cover.getMass();
                cargoSlots += cover.getCargoSlots();
                miningPower += cover.getMiningPower();
                scanPower += cover.getScanPower();
                constructionPower += cover.getConstructionPower();
                starlifterPower += cover.getStarlifterPower();
                logisticsPower += cover.getLogisticsPower();
                energyBuffer += cover.getEnergyBuffer();
                energyDraw += cover.getEnergyDraw();
                switch (cover.getPowerSource()) {
                    case STARLIGHT:
                        starlightGen += cover.getEnergyGen();
                        break;
                    case DYSON:
                        dysonGen += cover.getEnergyGen();
                        break;
                    case REMNANT:
                        remnantGen += cover.getEnergyGen();
                        break;
                    default:
                        energyGen += cover.getEnergyGen();
                }
                integrity += cover.getIntegrity();
                fuelCapacity += cover.getFuelCapacity();
                if (cover.isEngine()) {
                    thrusterCount++;
                    int type = cover.getEngineType()
                        .id();
                    if (!engineTypeSet) {
                        engineType = type;
                        engineTypeSet = true;
                    }
                    if (side != BACK_FACE) {
                        bd.note(Stat.THRUST, VoidcraftStatBreakdown.ENGINES_MISAIMED, cover.getThrust());
                    } else if (isExhaustBlocked(cell, cover)) {
                        bd.note(Stat.THRUST, VoidcraftStatBreakdown.ENGINES_BLOCKED, cover.getThrust());
                    } else {
                        thrust += cover.getThrust();
                        bd.add(Stat.THRUST, source, cover.getThrust());
                    }
                }
            }
        }

        return new VoidcraftStats(
            mass,
            thrust,
            cargoSlots,
            miningPower,
            scanPower,
            constructionPower,
            starlifterPower,
            logisticsPower,
            energyBuffer,
            energyDraw,
            energyGen,
            starlightGen,
            dysonGen,
            remnantGen,
            integrity,
            fuelCapacity,
            engineType,
            thrusterCount,
            frameTierInUse());
    }

    /** Returns the highest component or cover tier in use. */
    public int maxTier() {
        int max = 0;
        for (byte b : grid) {
            if (b != 0) {
                max = Math.max(
                    max,
                    VoidcraftComponent.fromGridValue(b)
                        .orElseThrow()
                        .getTier());
            }
        }
        for (byte b : coverGrid) {
            if (b != 0) {
                max = Math.max(
                    max,
                    VoidcraftCoverComponent.fromGridValue(b)
                        .orElseThrow()
                        .getTier());
            }
        }
        return max;
    }

    /**
     * Validates a digitizable ship.
     *
     * <p>
     * Cover-only components are rejected in full-block cells.
     *
     * <p>
     * All frames use one tier. Frame-mounted covers use the frame tier or a lower tier.
     *
     * <p>
     * Engine covers use the back face and have a clear exhaust path.
     *
     * <p>
     * A ship uses exactly one engine family.
     *
     * <p>
     * The blocked exhaust key is {@code voidcraft_engine_blocked}.
     *
     * <p>
     * Engine keys are {@code voidcraft_engine_mismatch} and {@code voidcraft_thruster_wrong_facing}.
     *
     * <p>
     * Tier and integrity keys are {@code voidcraft_cover_tier_too_high} and {@code voidcraft_integrity_too_low}.
     *
     * <p>
     * The frame mismatch key is {@code voidcraft_frame_tier_mismatch}.
     *
     * <p>
     * Structural keys are {@code voidcraft_cover_only_component} and {@code voidcraft_no_frame}.
     *
     * @param maxComponentTier the highest tier the assembler can digitize
     * @param errorsOut        the failure key list, or null
     * @return true when the blueprint is a valid ship
     */
    public boolean validate(int maxComponentTier, List<String> errorsOut) {
        List<String> errors = errorsOut == null ? new ArrayList<>() : errorsOut;
        boolean ok = true;

        if (componentCount() < VoidcraftConstants.MIN_COMPONENT_COUNT) {
            errors.add("voidcraft_too_small");
            ok = false;
        }

        if (count(VoidcraftComponent.CONTROLLER) != 1) {
            errors.add("voidcraft_controller_count");
            ok = false;
        }

        boolean coverOnlyPresent = false;
        for (byte b : grid) {
            if (b != 0 && VoidcraftComponent.fromGridValue(b)
                .orElseThrow()
                .isCoverOnly()) {
                coverOnlyPresent = true;
                break;
            }
        }
        if (coverOnlyPresent) {
            errors.add("voidcraft_cover_only_component");
            ok = false;
        }

        if (countFrames() < 1) {
            errors.add("voidcraft_no_frame");
            ok = false;
        }

        int frameTier = -1;
        boolean frameTierMismatch = false;
        for (byte b : grid) {
            if (b == 0) {
                continue;
            }
            VoidcraftComponent component = VoidcraftComponent.fromGridValue(b)
                .orElseThrow();
            if (component.isFrame()) {
                if (frameTier == -1) {
                    frameTier = component.getTier();
                } else if (component.getTier() != frameTier) {
                    frameTierMismatch = true;
                    break;
                }
            }
        }
        if (frameTierMismatch) {
            errors.add("voidcraft_frame_tier_mismatch");
            ok = false;
        }

        if (maxTier() > maxComponentTier) {
            errors.add("voidcraft_tier_too_high");
            ok = false;
        }

        if (count(VoidcraftComponent.SATELLITE_LAUNCHER) > 0 || count(VoidcraftComponent.STELLAR_INJECTOR) > 0
            || count(VoidcraftComponent.CONTINUUM_STABILIZER) > 0
            || count(VoidcraftComponent.STELLAR_LENS) > 0
            || count(VoidcraftComponent.STABILIZATION_MATRIX) > 0) {
            errors.add("voidcraft_launcher_station_only");
            ok = false;
        }

        boolean coverTierTooHigh = false;
        boolean internalComponent = false;
        for (int cell = 0; cell < grid.length; cell++) {
            int value = grid[cell];
            if (value == 0) {
                continue;
            }
            VoidcraftComponent component = VoidcraftComponent.fromGridValue(value)
                .orElseThrow();
            if (!component.isFrame()) {
                continue;
            }
            for (int side = 0; side < 6; side++) {
                int coverValue = coverGrid[cell * 6 + side];
                if (coverValue == 0) {
                    continue;
                }
                VoidcraftCoverComponent cover = VoidcraftCoverComponent.fromGridValue(coverValue)
                    .orElseThrow();
                if (cover.getTier() > component.getTier()) {
                    coverTierTooHigh = true;
                }
                int neighbour = neighborCell(cell, side);
                if (neighbour >= 0 && grid[neighbour] != 0
                    && VoidcraftComponent.fromGridValue(grid[neighbour])
                        .orElseThrow()
                        .isFrame()) {
                    internalComponent = true;
                }
            }
        }
        if (coverTierTooHigh) {
            errors.add("voidcraft_cover_tier_too_high");
            ok = false;
        }
        if (internalComponent) {
            errors.add("voidcraft_internal_component");
            ok = false;
        }

        boolean hasEngine = false;
        boolean wrongFacing = false;
        boolean blocked = false;
        boolean engineMismatch = false;
        int engineFamily = -1;
        for (int cell = 0; cell < grid.length; cell++) {
            for (int side = 0; side < 6; side++) {
                int value = coverGrid[cell * 6 + side];
                if (value == 0) {
                    continue;
                }
                VoidcraftCoverComponent cover = VoidcraftCoverComponent.fromGridValue(value)
                    .orElseThrow();
                if (cover.isEngine()) {
                    hasEngine = true;
                    int family = cover.getEngineType()
                        .id();
                    if (engineFamily == -1) {
                        engineFamily = family;
                    } else if (family != engineFamily) {
                        engineMismatch = true;
                    }
                    if (side != BACK_FACE) {
                        wrongFacing = true;
                    } else if (isExhaustBlocked(cell, cover)) {
                        blocked = true;
                    }
                }
            }
        }

        if (!hasEngine) {
            errors.add("voidcraft_no_engine");
            ok = false;
        }

        if (engineMismatch) {
            errors.add("voidcraft_engine_mismatch");
            ok = false;
        }

        if (wrongFacing) {
            errors.add("voidcraft_thruster_wrong_facing");
            ok = false;
        }

        if (blocked) {
            errors.add("voidcraft_engine_blocked");
            ok = false;
        }

        if (computeStats().integrity <= 0L) {
            errors.add("voidcraft_integrity_too_low");
            ok = false;
        }

        return ok;
    }

    /**
     * Validates a digitizable Voidbase.
     *
     * <p>
     * Structural rules match ship validation. Engine covers are forbidden on a base.
     *
     * @param maxComponentTier the highest tier the assembler can digitize
     * @param errorsOut        the failure key list, or null
     * @return true when the blueprint is a valid base
     */
    public boolean validateForBase(int maxComponentTier, List<String> errorsOut) {
        List<String> errors = errorsOut == null ? new ArrayList<>() : errorsOut;
        boolean ok = true;

        if (componentCount() < VoidcraftConstants.MIN_COMPONENT_COUNT) {
            errors.add("voidcraft_too_small");
            ok = false;
        }

        if (count(VoidcraftComponent.CONTROLLER) != 1) {
            errors.add("voidcraft_controller_count");
            ok = false;
        }

        boolean coverOnlyPresent = false;
        for (byte b : grid) {
            if (b != 0 && VoidcraftComponent.fromGridValue(b)
                .orElseThrow()
                .isCoverOnly()) {
                coverOnlyPresent = true;
                break;
            }
        }
        if (coverOnlyPresent) {
            errors.add("voidcraft_cover_only_component");
            ok = false;
        }

        if (countFrames() < 1) {
            errors.add("voidcraft_no_frame");
            ok = false;
        }

        int frameTier = -1;
        boolean frameTierMismatch = false;
        for (byte b : grid) {
            if (b == 0) {
                continue;
            }
            VoidcraftComponent component = VoidcraftComponent.fromGridValue(b)
                .orElseThrow();
            if (component.isFrame()) {
                if (frameTier == -1) {
                    frameTier = component.getTier();
                } else if (component.getTier() != frameTier) {
                    frameTierMismatch = true;
                    break;
                }
            }
        }
        if (frameTierMismatch) {
            errors.add("voidcraft_frame_tier_mismatch");
            ok = false;
        }

        if (maxTier() > maxComponentTier) {
            errors.add("voidcraft_tier_too_high");
            ok = false;
        }

        boolean coverTierTooHigh = false;
        boolean internalComponent = false;
        for (int cell = 0; cell < grid.length; cell++) {
            int value = grid[cell];
            if (value == 0) {
                continue;
            }
            VoidcraftComponent component = VoidcraftComponent.fromGridValue(value)
                .orElseThrow();
            if (!component.isFrame()) {
                continue;
            }
            for (int side = 0; side < 6; side++) {
                int coverValue = coverGrid[cell * 6 + side];
                if (coverValue == 0) {
                    continue;
                }
                VoidcraftCoverComponent cover = VoidcraftCoverComponent.fromGridValue(coverValue)
                    .orElseThrow();
                if (cover.getTier() > component.getTier()) {
                    coverTierTooHigh = true;
                }
                int neighbour = neighborCell(cell, side);
                if (neighbour >= 0 && grid[neighbour] != 0
                    && VoidcraftComponent.fromGridValue(grid[neighbour])
                        .orElseThrow()
                        .isFrame()) {
                    internalComponent = true;
                }
            }
        }
        if (coverTierTooHigh) {
            errors.add("voidcraft_cover_tier_too_high");
            ok = false;
        }
        if (internalComponent) {
            errors.add("voidcraft_internal_component");
            ok = false;
        }

        boolean hasEngine = false;
        for (int cell = 0; cell < grid.length && !hasEngine; cell++) {
            for (int side = 0; side < 6; side++) {
                int value = coverGrid[cell * 6 + side];
                if (value != 0 && VoidcraftCoverComponent.fromGridValue(value)
                    .orElseThrow()
                    .isEngine()) {
                    hasEngine = true;
                    break;
                }
            }
        }
        if (hasEngine) {
            errors.add("voidbase_thruster_forbidden");
            ok = false;
        }

        if (computeStats().integrity <= 0L) {
            errors.add("voidcraft_integrity_too_low");
            ok = false;
        }

        return ok;
    }

    /**
     * Returns required parts in stable catalog order.
     * 
     * @return part counts keyed by block or cover name
     */
    public java.util.Map<String, Long> partsList() {
        java.util.LinkedHashMap<String, Long> map = new java.util.LinkedHashMap<>();
        for (VoidcraftComponent component : VoidcraftComponent.ALL) {
            int count = count(component);
            if (count > 0) {
                map.put("block." + component.name(), (long) count);
            }
        }
        for (VoidcraftCoverComponent cover : VoidcraftCoverComponent.ALL) {
            int count = countCover(cover);
            if (count > 0) {
                map.put("cover." + cover.name(), (long) count);
            }
        }
        return java.util.Collections.unmodifiableMap(map);
    }

    /**
     * Returns reactor fuel required for launch.
     *
     * <p>
     * Mounted reactor counts multiply by per-unit fuel.
     * 
     * @return fuel requirements keyed by reactor cover
     */
    public java.util.Map<VoidcraftCoverComponent, Long> reactorLaunchFuel() {
        java.util.LinkedHashMap<VoidcraftCoverComponent, Long> map = new java.util.LinkedHashMap<>();
        for (VoidcraftCoverComponent cover : VoidcraftCoverComponent.ALL) {
            if (!cover.isReactor()) {
                continue;
            }
            int count = countCover(cover);
            if (count > 0) {
                map.put(cover, (long) count * cover.getLaunchFuel());
            }
        }
        return java.util.Collections.unmodifiableMap(map);
    }

    /** Returns a mutable copy of the component grid. */
    public byte[] copyGrid() {
        return grid.clone();
    }

    /** Returns a mutable copy of the facing grid. */
    public byte[] copyFacingGrid() {
        return facingGrid.clone();
    }

    /** Returns a mutable copy of the cover grid. */
    public byte[] copyCoverGrid() {
        return coverGrid.clone();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof VoidcraftBlueprint)) return false;
        VoidcraftBlueprint that = (VoidcraftBlueprint) o;
        return width == that.width && height == that.height
            && depth == that.depth
            && Arrays.equals(grid, that.grid)
            && Arrays.equals(facingGrid, that.facingGrid)
            && Arrays.equals(coverGrid, that.coverGrid);
    }

    @Override
    public int hashCode() {
        int result = width;
        result = 31 * result + height;
        result = 31 * result + depth;
        result = 31 * result + Arrays.hashCode(grid);
        result = 31 * result + Arrays.hashCode(facingGrid);
        result = 31 * result + Arrays.hashCode(coverGrid);
        return result;
    }
}
