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

import gregtech.api.logic.MachineMode;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobList;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.knob.Knobs;
import gregtech.api.logic.spec.StandardBehaviours.Measured;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.recipe.EnergyLines;
import gregtech.api.recipe.NeiRecipeView;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.OverclockCalculator;

/**
 * The spec of a multiblock class is a static field of the class. The default methods of {@link MTEMultiBlockBase} read
 * the modes, knobs, and behaviours from the spec of the nearest class with a spec.
 *
 * <pre>
 * 
 * public static final MachineSpec&lt;MTEIndustrialSifter&gt; SPEC = MachineSpec.builder(MTEIndustrialSifter.class)
 *     .speed(5.0)
 *     .euUsage(0.75)
 *     .parallelsPerVoltageTier(4)
 *     .build();
 * </pre>
 */
public final class MachineSpec<M extends MTEMultiBlockBase> {

    // Builder.build() runs in the static initializer of each machine class
    private static final Map<Class<?>, MachineSpec<?>> SPECS = new ConcurrentHashMap<>();
    private static final List<KnobEntry<?>> ENERGY_HATCH_KNOBS = List.of(
        new KnobEntry<>(Knobs.ENERGY_HATCH, MTEMultiBlockBase::getBestEnergyHatch),
        new KnobEntry<>(Knobs.ENERGY_HATCH_COUNT, MTEMultiBlockBase::countEnergyHatches));
    private static final MachineSpec<MTEMultiBlockBase> DEFAULT = builder(MTEMultiBlockBase.class).build();

    private final Class<M> machineClass;
    private final List<MachineMode> modes;
    private final List<KnobEntry<?>> knobs;
    private final List<Entry> entries;
    private final boolean usesEnergyHatches;
    @Nullable
    private final NeiSettings neiSettings;

    private MachineSpec(Builder<M> builder) {
        this.machineClass = builder.machineClass;
        this.modes = builder.modes;
        this.knobs = List.copyOf(builder.knobs);
        this.entries = List.copyOf(builder.entries);
        this.usesEnergyHatches = builder.usesEnergyHatches;
        this.neiSettings = builder.neiSettings;
    }

    public static <M extends MTEMultiBlockBase> Builder<M> builder(Class<? super M> machineClass) {
        return new Builder<>(machineClass, null);
    }

    /**
     * Starts from the modes, knobs, and behaviours of {@code parent}.
     *
     * @throws IllegalArgumentException when {@code parent} isn't the spec of a superclass of {@code machineClass}
     */
    public static <M extends MTEMultiBlockBase> Builder<M> builder(Class<? super M> machineClass,
        MachineSpec<?> parent) {
        if (!parent.machineClass.isAssignableFrom(machineClass)) {
            throw new IllegalArgumentException(
                "the spec of " + parent.machineClass.getName() + " can't be the parent of " + machineClass.getName());
        }
        return new Builder<>(machineClass, parent);
    }

    /** Returns the spec of the nearest class from {@code machineClass} up that has one. */
    public static MachineSpec<?> of(Class<?> machineClass) {
        for (Class<?> type = machineClass; type != null; type = type.getSuperclass()) {
            final MachineSpec<?> spec = SPECS.get(type);
            if (spec != null) return spec;
        }
        return DEFAULT;
    }

    public List<MachineMode> modes() {
        return modes;
    }

    public void declareKnobs(MTEMultiBlockBase placedMachine, KnobList knobList) {
        for (KnobEntry<?> knob : knobs) knob.addTo(knobList, placedMachine);
    }

    /** {@code machine} is the registered machine of the machine id. */
    public OverclockCalculator createCalculator(MTEMultiBlockBase machine, KnobValues knobs) {
        final OverclockCalculator calculator = new OverclockCalculator();
        if (usesEnergyHatches) calculator.setEUt(knobs.voltage())
            .setAmperage(knobs.amperage())
            .setAmperageOC(true);
        final List<Behaviour<MTEMultiBlockBase>> behaviours = listActiveBehaviours(knobs);
        sumStats(behaviours, machine, knobs).applyTo(calculator);
        for (Behaviour<MTEMultiBlockBase> behaviour : behaviours) behaviour.configure(calculator, machine, knobs);
        return calculator.setRecipeRule((copy, recipe) -> {
            OverclockCalculator result = copy;
            for (Behaviour<MTEMultiBlockBase> behaviour : behaviours) {
                result = behaviour.adjustForRecipe(result, machine, knobs, recipe);
            }
            return result;
        });
    }

    /** Returns the first failed check of the active parts. {@code machine} is the registered machine. */
    @Nonnull
    public CheckRecipeResult validateRecipe(MTEMultiBlockBase machine, KnobValues knobs, GTRecipe recipe) {
        final List<Behaviour<MTEMultiBlockBase>> behaviours = listActiveBehaviours(knobs);
        final StatTotals totals = sumStats(behaviours, machine, knobs);
        for (Behaviour<MTEMultiBlockBase> behaviour : behaviours) {
            final CheckRecipeResult result = behaviour.check(totals, machine, knobs, recipe);
            if (!result.wasSuccessful()) return result;
        }
        return CheckRecipeResultRegistry.SUCCESSFUL;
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
            if (entry.behaviour() instanceof Measured measured) {
                statLines.add(new StatLine(entry.conditions(), survey.measureStat(measured.stat(), measured.value())));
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

            final Measured first = (Measured) merged.get(index)
                .behaviour();
            final Measured second = (Measured) entry.behaviour();
            final Measured total = new Measured(
                first.stat(),
                (machine, knobs) -> first.stat()
                    .combine()
                    .applyAsDouble(
                        first.value()
                            .applyAsDouble(machine, knobs),
                        second.value()
                            .applyAsDouble(machine, knobs)));
            if (survey.measureStat(total.stat(), total.value()) instanceof StatShape.Range) merged.add(entry);
            else merged.set(index, new Entry(entry.conditions(), total, null, true));
        }
        return merged;
    }

    /**
     * Returns -1 when {@code entry} isn't a shown measured entry, or {@code merged} doesn't have a measured entry of
     * the same stat and conditions.
     */
    private static int findMeasuredEntry(List<Entry> merged, Entry entry) {
        if (!(entry.isShown() && entry.langKey() == null && entry.behaviour() instanceof Measured measured)) return -1;
        for (int index = 0; index < merged.size(); index++) {
            final Entry other = merged.get(index);
            final boolean isSameStat = other.isShown() && other.langKey() == null
                && other.behaviour() instanceof Measured otherMeasured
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

    /** Returns the NEI recipe view of {@link Builder#neiRecipeView}, or {@code null} when the spec doesn't have one. */
    @Nullable
    public NeiRecipeView createNeiRecipeView(MTEMultiBlockBase machine) {
        if (neiSettings == null) return null;

        KnobValues firstValues = new KnobValues();
        for (Knob<?> knob : listSampledKnobs()) firstValues = Survey.withValueAt(firstValues, knob, 0);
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

    private List<Behaviour<MTEMultiBlockBase>> listActiveBehaviours(KnobValues knobs) {
        final List<Behaviour<MTEMultiBlockBase>> behaviours = new ArrayList<>();
        for (Entry entry : entries) {
            if (entry.isActive(knobs)) behaviours.add(entry.behaviour());
        }
        return behaviours;
    }

    private static StatTotals sumStats(List<Behaviour<MTEMultiBlockBase>> behaviours, MTEMultiBlockBase machine,
        KnobValues knobs) {
        final StatTotals totals = new StatTotals();
        for (Behaviour<MTEMultiBlockBase> behaviour : behaviours) behaviour.contribute(totals, machine, knobs);
        return totals;
    }

    public static final class Builder<M extends MTEMultiBlockBase> extends Scope<M, Builder<M>> {

        private List<MachineMode> modes;
        private final List<KnobEntry<?>> knobs;
        private boolean usesEnergyHatches;
        @Nullable
        private NeiSettings neiSettings;

        // the class literal of a generic machine class, such as `MTEPurificationUnitBase.class`, is raw
        @SuppressWarnings("unchecked")
        private Builder(Class<? super M> machineClass, @Nullable MachineSpec<?> parent) {
            super(
                (Class<M>) machineClass,
                parent == null ? new ArrayList<>() : new ArrayList<>(parent.entries),
                List.of(),
                true);
            this.modes = parent == null ? List.of() : parent.modes;
            this.knobs = new ArrayList<>(parent == null ? ENERGY_HATCH_KNOBS : parent.knobs);
            this.usesEnergyHatches = parent == null || parent.usesEnergyHatches;
            this.neiSettings = parent == null ? null : parent.neiSettings;
        }

        public Builder<M> modes(MachineMode... machineModes) {
            return modes(List.of(machineModes));
        }

        /** The first mode is the default, and the modes are in the order of the mode button. */
        public Builder<M> modes(List<MachineMode> machineModes) {
            this.modes = List.copyOf(machineModes);
            return this;
        }

        /**
         * Adds a knob whose value {@code getter} reads from a placed machine. The getter replaces the getter of a knob
         * of the parent spec, or of an energy hatch knob.
         */
        public <T> Builder<M> knob(Knob<T> knob, Function<M, T> getter) {
            final KnobEntry<T> entry = new KnobEntry<>(knob, machine -> getter.apply(machineClass.cast(machine)));
            final int index = indexOfKnob(knob);
            if (index < 0) knobs.add(entry);
            else knobs.set(index, entry);
            return this;
        }

        public <T> Builder<M> knob(Knob<T> knob) {
            return knob(knob, machine -> machine.getKnob(knob));
        }

        private int indexOfKnob(Knob<?> knob) {
            for (int index = 0; index < knobs.size(); index++) {
                if (knobs.get(index)
                    .knob() == knob) return index;
            }
            return -1;
        }

        /** Drops the energy hatch knobs, and the voltage and amperage of the hatches in the calculator. */
        public Builder<M> withoutEnergyHatches() {
            knobs.removeAll(ENERGY_HATCH_KNOBS);
            usesEnergyHatches = false;
            return this;
        }

        public Builder<M> neiRecipeView(Function<M, String> tierLabel, EnergyLines energyLines) {
            return neiRecipeView((machine, firstValues) -> firstValues, tierLabel, energyLines);
        }

        /**
         * Gives the machine an NEI page with the recipes that the machine runs at the knob values of {@code neiKnobs},
         * and with the overclocks of the machine at those values. {@code neiKnobs} takes the registered machine and
         * each knob at the first value. {@code tierLabel} returns the tier in the title of the page, and
         * {@code energyLines} draws the lines below each recipe.
         */
        public Builder<M> neiRecipeView(BiFunction<M, KnobValues, KnobValues> neiKnobs, Function<M, String> tierLabel,
            EnergyLines energyLines) {
            this.neiSettings = new NeiSettings(
                (machine, firstValues) -> neiKnobs.apply(machineClass.cast(machine), firstValues),
                machine -> tierLabel.apply(machineClass.cast(machine)),
                energyLines);
            return this;
        }

        public MachineSpec<M> buildParent() {
            return new MachineSpec<>(this);
        }

        /** @throws IllegalStateException when the machine class has a spec already */
        public MachineSpec<M> build() {
            final MachineSpec<M> spec = new MachineSpec<>(this);
            if (SPECS.putIfAbsent(machineClass, spec) != null) {
                throw new IllegalStateException("a second spec for " + machineClass.getName());
            }
            return spec;
        }

        @Override
        Builder<M> self() {
            return this;
        }
    }

    private record NeiSettings(BiFunction<MTEMultiBlockBase, KnobValues, KnobValues> knobs,
        Function<MTEMultiBlockBase, String> tierLabel, EnergyLines energyLines) {}

    /** {@code conditions} are the conditions of the sub-builders around the stat. */
    public record StatLine(List<Condition> conditions, StatShape shape) {}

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
