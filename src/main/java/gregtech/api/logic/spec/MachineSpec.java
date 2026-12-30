package gregtech.api.logic.spec;

import static net.minecraft.util.StatCollector.translateToLocal;
import static net.minecraft.util.StatCollector.translateToLocalFormatted;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.Function;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.logic.MachineMode;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobList;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.knob.Knobs;
import gregtech.api.logic.spec.StandardBehaviours.Measured;
import gregtech.api.logic.spec.StandardBehaviours.RunningFluid;
import gregtech.api.metatileentity.implementations.MTEGeneratorMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.recipe.EnergyLines;
import gregtech.api.recipe.NeiRecipeView;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.util.FuelCalculator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.OverclockCalculator;
import tectech.thing.metaTileEntity.multi.base.TTGeneratorMultiblockBase;

/**
 * Has the modes, the knobs, and the numbers of a multiblock. The recipe logic, the tooltip, and the NEI pages read the
 * numbers from the spec. A multiblock class without a spec uses the spec of the nearest superclass.
 *
 * <pre>
 *
 * public static final MachineSpec&lt;MTEIndustrialSifter&gt; SPEC = MachineSpec.machineBuilder(MTEIndustrialSifter.class)
 *     .speed(5.0)
 *     .euUsage(0.75)
 *     .parallelsPerVoltageTier(4)
 *     .build();
 * </pre>
 */
public final class MachineSpec<M extends MTEMultiBlockBase> {

    // SpecBuilder.build() runs in the static initializer of each machine class
    private static final Map<Class<?>, MachineSpec<?>> SPECS = new ConcurrentHashMap<>();
    private static final List<KnobEntry<?>> ENERGY_HATCH_KNOBS = List.of(
        new KnobEntry<>(Knobs.ENERGY_HATCH, MTEMultiBlockBase::getBestEnergyHatch),
        new KnobEntry<>(Knobs.ENERGY_HATCH_COUNT, MTEMultiBlockBase::countEnergyHatches));
    private static final MachineSpec<MTEMultiBlockBase> DEFAULT = machineBuilder(MTEMultiBlockBase.class).build();

    private final Class<M> machineClass;
    private final List<MachineMode> modes;
    private final List<KnobEntry<?>> knobs;
    private final List<Entry> entries;
    private final boolean isGenerator;
    private final boolean usesEnergyHatches;
    private final boolean needsRunningFluids;
    @Nullable
    private final NeiSettings neiSettings;
    private final List<Knob<?>> wailaKnobs;
    private final List<Stat<?>> wailaStats;

    private MachineSpec(Declarations<M> declarations) {
        this.machineClass = declarations.machineClass;
        this.modes = declarations.modes;
        this.knobs = List.copyOf(declarations.knobs);
        this.entries = List.copyOf(declarations.entries);
        this.isGenerator = isGeneratorClass(machineClass);
        this.usesEnergyHatches = declarations.usesEnergyHatches;
        this.needsRunningFluids = entries.stream()
            .anyMatch(entry -> entry.behaviour() instanceof RunningFluid);
        this.neiSettings = declarations.neiSettings;
        this.wailaKnobs = List.copyOf(declarations.wailaKnobs);
        this.wailaStats = List.copyOf(declarations.wailaStats);
    }

    public static <M extends MTEMultiBlockBase> MachineBuilder<M> machineBuilder(Class<? super M> machineClass) {
        return new MachineBuilder<>(machineClass, null);
    }

    /**
     * Starts from the modes, knobs, and behaviours of {@code parent}.
     *
     * @throws IllegalArgumentException when {@code parent} isn't the spec of a superclass of {@code machineClass}, or
     *                                  when {@code machineClass} is a generator
     */
    public static <M extends MTEMultiBlockBase> MachineBuilder<M> machineBuilder(Class<? super M> machineClass,
        MachineSpec<?> parent) {
        return new MachineBuilder<>(machineClass, parent);
    }

    public static <M extends MTEGeneratorMultiBlockBase<?>> GeneratorBuilder<M> generatorBuilder(
        Class<M> machineClass) {
        return new GeneratorBuilder<>(machineClass, null);
    }

    // an overload of `generatorBuilder()` would have the same erasure
    public static <M extends TTGeneratorMultiblockBase> GeneratorBuilder<M> tecTechGeneratorBuilder(
        Class<M> machineClass) {
        return new GeneratorBuilder<>(machineClass, null);
    }

    /**
     * Starts from the modes, knobs, and behaviours of {@code parent}.
     *
     * @throws IllegalArgumentException when {@code parent} isn't the generator spec of a superclass of
     *                                  {@code machineClass}
     */
    public static <M extends MTEGeneratorMultiBlockBase<?>> GeneratorBuilder<M> generatorBuilder(Class<M> machineClass,
        MachineSpec<?> parent) {
        return new GeneratorBuilder<>(machineClass, parent);
    }

    /** Returns the spec of the nearest class from {@code machineClass} up that has one. */
    public static MachineSpec<?> of(Class<?> machineClass) {
        for (Class<?> type = machineClass; type != null; type = type.getSuperclass()) {
            final MachineSpec<?> spec = SPECS.get(type);
            if (spec != null) return spec;
        }
        return DEFAULT;
    }

    private static boolean isGeneratorClass(Class<?> machineClass) {
        return MTEGeneratorMultiBlockBase.class.isAssignableFrom(machineClass)
            || TTGeneratorMultiblockBase.class.isAssignableFrom(machineClass);
    }

    public boolean isGenerator() {
        return isGenerator;
    }

    public List<MachineMode> modes() {
        return modes;
    }

    public void declareKnobs(MTEMultiBlockBase placedMachine, KnobList knobList) {
        for (KnobEntry<?> knob : knobs) knob.addTo(knobList, placedMachine);
    }

    /** The calculator of a generator has the default numbers. */
    public OverclockCalculator createCalculator(MTEMultiBlockBase machine, KnobValues knobs) {
        final OverclockCalculator calculator = new OverclockCalculator();
        if (isGenerator) return calculator;

        if (usesEnergyHatches) calculator.setEUt(knobs.voltage())
            .setAmperage(knobs.amperage())
            .setAmperageOC(true);
        final List<Behaviour<MTEMultiBlockBase, OverclockCalculator>> behaviours = listActiveBehaviours(knobs);
        return configureCalculator(calculator, behaviours, machine, knobs)
            .setRecipeRule((copy, recipe) -> adjustForRecipe(copy, behaviours, machine, knobs, recipe));
    }

    public FuelCalculator createFuelCalculator(MTEMultiBlockBase machine, KnobValues knobs) {
        final List<Behaviour<MTEMultiBlockBase, FuelCalculator>> behaviours = listActiveBehaviours(knobs);
        return configureCalculator(new FuelCalculator(), behaviours, machine, knobs)
            .setFuelRule((copy, fuel) -> adjustForRecipe(copy, behaviours, machine, knobs, fuel));
    }

    private static <C> C configureCalculator(C calculator, List<Behaviour<MTEMultiBlockBase, C>> behaviours,
        MTEMultiBlockBase machine, KnobValues knobs) {
        sumStats(behaviours, machine, knobs).applyTo(calculator);
        for (Behaviour<MTEMultiBlockBase, C> behaviour : behaviours) behaviour.configure(calculator, machine, knobs);
        return calculator;
    }

    private static <C> C adjustForRecipe(C calculator, List<Behaviour<MTEMultiBlockBase, C>> behaviours,
        MTEMultiBlockBase machine, KnobValues knobs, GTRecipe recipe) {
        C result = calculator;
        for (Behaviour<MTEMultiBlockBase, C> behaviour : behaviours) {
            result = behaviour.adjustForRecipe(result, machine, knobs, recipe);
        }
        return result;
    }

    /** Returns the first failed check of the active parts. */
    @Nonnull
    public CheckRecipeResult validateRecipe(MTEMultiBlockBase machine, KnobValues knobs, GTRecipe recipe) {
        final List<Behaviour<MTEMultiBlockBase, Object>> behaviours = listActiveBehaviours(knobs);
        final StatTotals<Object> totals = sumStats(behaviours, machine, knobs);
        for (Behaviour<MTEMultiBlockBase, Object> behaviour : behaviours) {
            final CheckRecipeResult result = behaviour.check(totals, machine, knobs, recipe);
            if (!result.wasSuccessful()) return result;
        }
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    public boolean needsRunningFluids() {
        return needsRunningFluids;
    }

    /** Returns the amount per second of each {@link MachineScope#runningFluid} that is active at the knob values. */
    public List<FluidStack> listRunningFluids(KnobValues knobs) {
        final List<FluidStack> fluids = new ArrayList<>();
        for (Behaviour<MTEMultiBlockBase, ?> behaviour : listActiveBehaviours(knobs)) {
            if (behaviour instanceof RunningFluid runningFluid) fluids.add(
                runningFluid.fluidPerSecond()
                    .get());
        }
        return fluids;
    }

    /**
     * Returns the tooltip lines of the parts in code order. The standard texts of one sub-builder share a line. Each
     * text of a lang key, and each standard text outside a sub-builder, has a separate line.
     */
    public List<String> describe(MTEMultiBlockBase machine) {
        final Survey survey = new Survey(machine, this);
        final List<ScopeLine> scopeLines = new ArrayList<>();
        final Map<List<Condition>, ScopeLine> standardLines = new HashMap<>();
        for (Entry entry : mergeMeasuredEntries(survey)) {
            if (!entry.isShown()) continue;
            if (entry.langKey() != null) {
                scopeLines.add(new ScopeLine(entry.conditions(), List.of(translateToLocal(entry.langKey()))));
                continue;
            }
            final String text = entry.behaviour()
                .describe(survey);
            if (text == null) continue;
            if (entry.conditions()
                .isEmpty()) {
                scopeLines.add(new ScopeLine(List.of(), List.of(text)));
                continue;
            }

            ScopeLine line = standardLines.get(entry.conditions());
            if (line == null) {
                line = new ScopeLine(entry.conditions(), new ArrayList<>());
                standardLines.put(entry.conditions(), line);
                scopeLines.add(line);
            }
            line.texts()
                .add(text);
        }

        final List<String> lines = new ArrayList<>();
        for (ScopeLine line : scopeLines) lines.add(line.formatLine());
        return lines;
    }

    /** Returns the stat lines of the tooltip as numbers, such as for a table in a guide. */
    public List<StatLine> measureStats(MTEMultiBlockBase machine) {
        final Survey survey = new Survey(machine, this);
        final List<StatLine> statLines = new ArrayList<>();
        for (Entry entry : mergeMeasuredEntries(survey)) {
            if (entry.behaviour() instanceof Measured<?>measured) {
                final StatShape shape = survey.measureStat(measured.stat(), measured.value());
                statLines.add(new StatLine(entry.conditions(), measured.stat(), shape));
            }
        }
        return statLines;
    }

    /**
     * Returns the entries with the measured entries of one stat and conditions joined, when the survey fits the total
     * of the stat to a shape. The total of {@code .parallels(16).parallelsPerUnit(OVEN_WIDTH, 8)} fits one line.
     *
     * <pre>
     *     16 Parallels, +8 Parallels per Coke Oven Width
     * </pre>
     */
    private List<Entry> mergeMeasuredEntries(Survey survey) {
        final List<Entry> merged = new ArrayList<>();
        for (Entry entry : entries) {
            final int index = findMeasuredEntry(merged, entry);
            if (index < 0) {
                merged.add(entry);
                continue;
            }

            final Measured<?> total = joinMeasured(
                (Measured<?>) merged.get(index)
                    .behaviour(),
                (Measured<?>) entry.behaviour());
            if (survey.measureStat(total.stat(), total.value()) instanceof StatShape.Range) merged.add(entry);
            else merged.set(index, new Entry(entry.conditions(), total, null, true));
        }
        return merged;
    }

    private static <C> Measured<C> joinMeasured(Measured<C> first, Measured<?> second) {
        return new Measured<>(
            first.stat(),
            (machine, knobs) -> first.stat()
                .combine()
                .applyAsDouble(
                    first.value()
                        .applyAsDouble(machine, knobs),
                    second.value()
                        .applyAsDouble(machine, knobs)));
    }

    /**
     * Returns -1 when {@code entry} isn't a shown measured entry, or {@code merged} doesn't have a measured entry of
     * the same stat and conditions.
     */
    private static int findMeasuredEntry(List<Entry> merged, Entry entry) {
        if (!(entry.isShown() && entry.langKey() == null && entry.behaviour() instanceof Measured<?>measured))
            return -1;
        for (int index = 0; index < merged.size(); index++) {
            final Entry other = merged.get(index);
            final boolean isSameStat = other.isShown() && other.langKey() == null
                && other.behaviour() instanceof Measured<?>otherMeasured
                && otherMeasured.stat() == measured.stat();
            if (isSameStat && other.conditions()
                .equals(entry.conditions())) return index;
        }
        return -1;
    }

    List<Knob<?>> listSampledKnobs() {
        final List<Knob<?>> sampledKnobs = new ArrayList<>();
        if (!modes.isEmpty()) sampledKnobs.add(Knobs.mode(modes));
        for (KnobEntry<?> entry : knobs) sampledKnobs.add(entry.knob());
        return sampledKnobs;
    }

    /**
     * Returns the NEI recipe view of {@link MachineBuilder#neiRecipeView}, or {@code null} when the spec doesn't have
     * one.
     */
    @Nullable
    public NeiRecipeView createNeiRecipeView(MTEMultiBlockBase machine) {
        if (neiSettings == null) return null;

        KnobValues firstValues = new KnobValues();
        for (Knob<?> knob : listSampledKnobs()) firstValues = firstValues.withValueAt(knob, 0);
        final KnobValues neiKnobs = neiSettings.knobs()
            .apply(machine, firstValues);
        final OverclockCalculator neiCalculator = machine.createCalculator(neiKnobs);
        return NeiRecipeView.ofNoOverclock((byte) GTUtility.getTier(neiCalculator.getEUt()), 1)
            .withTierLabel(
                neiSettings.tierLabel()
                    .apply(machine))
            .withCalculator((template, recipe) -> neiCalculator.forRecipe(recipe))
            .withRecipeCheck(
                recipe -> machine.validateRecipe(neiKnobs, recipe)
                    .wasSuccessful())
            .withEnergyLines(neiSettings.energyLines());
    }

    // a generator spec has behaviours of FuelCalculator, and any other spec has behaviours of OverclockCalculator
    @SuppressWarnings("unchecked")
    private <C> List<Behaviour<MTEMultiBlockBase, C>> listActiveBehaviours(KnobValues knobs) {
        final List<Behaviour<MTEMultiBlockBase, C>> behaviours = new ArrayList<>();
        for (Entry entry : entries) {
            if (entry.isActive(knobs)) behaviours.add((Behaviour<MTEMultiBlockBase, C>) entry.behaviour());
        }
        return behaviours;
    }

    private static <C> StatTotals<C> sumStats(List<Behaviour<MTEMultiBlockBase, C>> behaviours,
        MTEMultiBlockBase machine, KnobValues knobs) {
        final StatTotals<C> totals = new StatTotals<>();
        for (Behaviour<MTEMultiBlockBase, C> behaviour : behaviours) behaviour.contribute(totals, machine, knobs);
        return totals;
    }

    /** Returns the values of the lines of {@link #describeWailaValues}. */
    public NBTTagCompound writeWailaValues(MTEMultiBlockBase machine, KnobValues knobs) {
        final NBTTagCompound wailaTag = new NBTTagCompound();
        for (Knob<?> knob : wailaKnobs) wailaTag.setInteger(knob.id, knobs.index(knob));
        if (wailaStats.isEmpty()) return wailaTag;

        final StatTotals<?> totals = sumStats(listActiveBehaviours(knobs), machine, knobs);
        for (Stat<?> stat : wailaStats) wailaTag.setDouble(stat.id(), totals.get(stat));
        return wailaTag;
    }

    /** Call only on the client. A dedicated server doesn't have the lang file of the player. */
    public List<String> describeWailaValues(NBTTagCompound wailaTag) {
        final List<String> lines = new ArrayList<>();
        for (Knob<?> knob : wailaKnobs) {
            final int index = wailaTag.getInteger(knob.id);
            if (index < 0) continue;
            lines.add(
                translateToLocalFormatted("gt.spec.waila_value", translateToLocal(knob.nameKey), knob.labelAt(index)));
        }
        for (Stat<?> stat : wailaStats) lines.add(stat.describeWithName(wailaTag.getDouble(stat.id())));
        return lines;
    }

    /**
     * {@link MachineBuilder} and {@link GeneratorBuilder} share these methods. {@link #build} registers the spec of the
     * machine class.
     */
    public sealed interface SpecBuilder<M extends MTEMultiBlockBase, S extends SpecBuilder<M, S>> permits MachineBuilder,GeneratorBuilder {

        default S modes(MachineMode... machineModes) {
            return modes(List.of(machineModes));
        }

        /** The first mode is the default, and the modes are in the order of the mode button. */
        @SuppressWarnings("unchecked")
        default S modes(List<MachineMode> machineModes) {
            readDeclarations().modes = List.copyOf(machineModes);
            return (S) this;
        }

        /**
         * Adds a knob whose value {@code getter} reads from a placed machine. The getter replaces the getter of a knob
         * of the parent spec, or of an energy hatch knob.
         */
        @SuppressWarnings("unchecked")
        default <T> S knob(Knob<T> knob, Function<M, T> getter) {
            readDeclarations().putKnob(knob, getter);
            return (S) this;
        }

        default <T> S knob(Knob<T> knob) {
            return knob(knob, machine -> machine.getKnob(knob));
        }

        /**
         * Adds a WAILA line with the value of each knob on the placed machine.
         *
         * @throws IllegalArgumentException when the spec doesn't have one of the knobs yet
         */
        @SuppressWarnings("unchecked")
        default S showInWaila(Knob<?>... wailaKnobs) {
            for (Knob<?> knob : wailaKnobs) readDeclarations().addWailaKnob(knob);
            return (S) this;
        }

        /** Adds a WAILA line with the total of each stat on the placed machine. */
        @SuppressWarnings("unchecked")
        default S showInWaila(Stat<?>... wailaStats) {
            readDeclarations().wailaStats.addAll(List.of(wailaStats));
            return (S) this;
        }

        default MachineSpec<M> buildParent() {
            return new MachineSpec<>(readDeclarations());
        }

        /** @throws IllegalStateException when the machine class has a spec already */
        default MachineSpec<M> build() {
            final MachineSpec<M> spec = new MachineSpec<>(readDeclarations());
            if (SPECS.putIfAbsent(spec.machineClass, spec) != null) {
                throw new IllegalStateException("a second spec for " + spec.machineClass.getName());
            }
            return spec;
        }

        // the builder of a SpecBuilder<M, S> collects the declarations of the spec of M
        @SuppressWarnings("unchecked")
        private Declarations<M> readDeclarations() {
            final Declarations<?> declarations = switch (this) {
                case MachineBuilder<?> builder -> builder.declarations;
                case GeneratorBuilder<?> builder -> builder.declarations;
            };
            return (Declarations<M>) declarations;
        }
    }

    /** A machine spec starts with the energy hatch knobs. */
    public static final class MachineBuilder<M extends MTEMultiBlockBase> extends MachineScope<M, MachineBuilder<M>>
        implements SpecBuilder<M, MachineBuilder<M>> {

        private final Declarations<M> declarations;

        private MachineBuilder(Class<? super M> machineClass, @Nullable MachineSpec<?> parent) {
            this(new Declarations<>(machineClass, parent, ENERGY_HATCH_KNOBS));
        }

        private MachineBuilder(Declarations<M> declarations) {
            super(declarations.machineClass, declarations.entries, List.of(), true);
            if (isGeneratorClass(declarations.machineClass)) {
                throw new IllegalArgumentException(
                    declarations.machineClass.getName()
                        + " is a generator. Start its spec with generatorBuilder() or tecTechGeneratorBuilder()");
            }
            this.declarations = declarations;
        }

        /** Drops the energy hatch knobs, and the voltage and amperage of the hatches in the calculator. */
        public MachineBuilder<M> withoutEnergyHatches() {
            declarations.knobs.removeAll(ENERGY_HATCH_KNOBS);
            declarations.usesEnergyHatches = false;
            return this;
        }

        public MachineBuilder<M> neiRecipeView(Function<M, String> tierLabel, EnergyLines energyLines) {
            return neiRecipeView((machine, firstValues) -> firstValues, tierLabel, energyLines);
        }

        /**
         * Gives the machine an NEI page with the recipes that the machine runs at the knob values of {@code neiKnobs},
         * and with the overclocks of the machine at those values. {@code neiKnobs} takes the registered machine and
         * each knob at the first value. {@code tierLabel} returns the tier in the title of the page, and
         * {@code energyLines} draws the lines below each recipe.
         */
        public MachineBuilder<M> neiRecipeView(BiFunction<M, KnobValues, KnobValues> neiKnobs,
            Function<M, String> tierLabel, EnergyLines energyLines) {
            declarations.neiSettings = new NeiSettings(
                (machine, firstValues) -> neiKnobs.apply(machineClass.cast(machine), firstValues),
                machine -> tierLabel.apply(machineClass.cast(machine)),
                energyLines);
            return this;
        }

        @Override
        MachineBuilder<M> self() {
            return this;
        }
    }

    /** A generator spec doesn't have the energy hatch knobs. */
    public static final class GeneratorBuilder<M extends MTEMultiBlockBase>
        extends GeneratorScope<M, GeneratorBuilder<M>> implements SpecBuilder<M, GeneratorBuilder<M>> {

        private final Declarations<M> declarations;

        private GeneratorBuilder(Class<M> machineClass, @Nullable MachineSpec<?> parent) {
            this(new Declarations<>(machineClass, parent, List.of()));
            if (parent != null && !parent.isGenerator) {
                throw new IllegalArgumentException(
                    "the spec of " + parent.machineClass.getName() + " isn't the spec of a generator");
            }
        }

        private GeneratorBuilder(Declarations<M> declarations) {
            super(declarations.machineClass, declarations.entries, List.of(), true);
            this.declarations = declarations;
        }

        @Override
        GeneratorBuilder<M> self() {
            return this;
        }
    }

    private static final class Declarations<M extends MTEMultiBlockBase> {

        private final Class<M> machineClass;
        private final List<Entry> entries;
        private List<MachineMode> modes;
        private final List<KnobEntry<?>> knobs;
        private final List<Knob<?>> wailaKnobs;
        private final List<Stat<?>> wailaStats;
        private boolean usesEnergyHatches;
        @Nullable
        private NeiSettings neiSettings;

        // the class literal of a generic machine class, such as `MTEPurificationUnitBase.class`, is raw
        @SuppressWarnings("unchecked")
        private Declarations(Class<? super M> machineClass, @Nullable MachineSpec<?> parent,
            List<KnobEntry<?>> firstKnobs) {
            if (parent != null && !parent.machineClass.isAssignableFrom(machineClass)) {
                throw new IllegalArgumentException(
                    "the spec of " + parent.machineClass.getName()
                        + " can't be the parent of "
                        + machineClass.getName());
            }
            this.machineClass = (Class<M>) machineClass;
            this.entries = parent == null ? new ArrayList<>() : new ArrayList<>(parent.entries);
            this.modes = parent == null ? List.of() : parent.modes;
            this.knobs = new ArrayList<>(parent == null ? firstKnobs : parent.knobs);
            this.wailaKnobs = parent == null ? new ArrayList<>() : new ArrayList<>(parent.wailaKnobs);
            this.wailaStats = parent == null ? new ArrayList<>() : new ArrayList<>(parent.wailaStats);
            this.usesEnergyHatches = parent == null || parent.usesEnergyHatches;
            this.neiSettings = parent == null ? null : parent.neiSettings;
        }

        private <T> void putKnob(Knob<T> knob, Function<M, T> getter) {
            final KnobEntry<T> entry = new KnobEntry<>(knob, machine -> getter.apply(machineClass.cast(machine)));
            for (int index = 0; index < knobs.size(); index++) {
                if (knobs.get(index)
                    .knob() == knob) {
                    knobs.set(index, entry);
                    return;
                }
            }
            knobs.add(entry);
        }

        private void addWailaKnob(Knob<?> knob) {
            final boolean isDeclared = knobs.stream()
                .anyMatch(entry -> entry.knob().id.equals(knob.id));
            if (!isDeclared) {
                throw new IllegalArgumentException(
                    "the spec of " + machineClass.getName() + " doesn't have the knob " + knob.id);
            }
            wailaKnobs.add(knob);
        }
    }

    private record NeiSettings(BiFunction<MTEMultiBlockBase, KnobValues, KnobValues> knobs,
        Function<MTEMultiBlockBase, String> tierLabel, EnergyLines energyLines) {}

    /** {@code conditions} are the conditions of the sub-builders around the stat. */
    public record StatLine(List<Condition> conditions, Stat<?> stat, StatShape shape) {}

    /** A line has the texts of the parts of one sub-builder, or the text of one lang key. */
    private record ScopeLine(List<Condition> conditions, List<String> texts) {

        String formatLine() {
            final String text = String.join(", ", texts);
            if (conditions.isEmpty()) return text;

            final List<String> scopes = new ArrayList<>();
            for (Condition condition : conditions) scopes.add(condition.describe());
            return translateToLocalFormatted("gt.spec.scoped_line", String.join(", ", scopes), text);
        }
    }

    private record KnobEntry<T> (Knob<T> knob, Function<MTEMultiBlockBase, T> getter) {

        void addTo(KnobList knobList, MTEMultiBlockBase placedMachine) {
            knobList.add(knob, () -> readValue(placedMachine));
        }

        // an unformed machine doesn't have the values of the structure knobs
        private T readValue(MTEMultiBlockBase placedMachine) {
            final T value = getter.apply(placedMachine);
            if (value != null || knob.hasNone()) return value;
            return knob.values()
                .get(0);
        }
    }
}
