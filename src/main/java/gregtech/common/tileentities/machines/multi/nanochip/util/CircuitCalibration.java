package gregtech.common.tileentities.machines.multi.nanochip.util;

import static gregtech.common.tileentities.machines.multi.nanochip.MTENanochipAssemblyComplex.CALIBRATION_MAX;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import gregtech.common.tileentities.machines.multi.nanochip.MTENanochipAssemblyComplex;

public enum CircuitCalibration {

    // spotless:off
    NONE(CalibrationThreshold.EMPTY, CalibrationThreshold.EMPTY, CalibrationThreshold.EMPTY),

    PRIMITIVE(
        new CalibrationThreshold("primitive.1", 0.4),
        new CalibrationThreshold("primitive.2", 0.8),
        new CalibrationThreshold("primitive.3", 1)
    ),
    CRYSTAL(
        new CalibrationThreshold("crystal.1", 0.3, 0.8f, 1),
        new CalibrationThreshold("crystal.2", 0.6, 0.8f, 0.8f),
        new CalibrationThreshold("crystal.3", 0.9, 0.8f, 0.8f)
    ),
    WETWARE(
        new CalibrationThreshold("wetware.1", 0.3, 0.8f, 1),
        new CalibrationThreshold("wetware.2", 0.6, 0.8f, 0.8f),
        new CalibrationThreshold("wetware.3", 0.9, 0.8f, 0.8f)
    ),
    BIO(
        new CalibrationThreshold("bioware.1", 0.25, 0.8f, 1),
        new CalibrationThreshold("bioware.2", 0.5, 0.8f, 0.8f),
        new CalibrationThreshold("bioware.3", 0.75, 0.8f, 0.8f)
    ),
    OPTICAL(
        new CalibrationThreshold("optical.1", 0.25, 0.8f, 1),
        new CalibrationThreshold("optical.2", 0.5, 0.8f, 0.8f),
        new CalibrationThreshold("optical.3", 0.75, 0.8f, 0.8f)
    ),
    EXOTIC( // Unimplemented
        new CalibrationThreshold("", 0.2),
        new CalibrationThreshold("", 0.4),
        new CalibrationThreshold("", 0.6)
    ),
    COSMIC( // Unimplemented
        new CalibrationThreshold("", 0.2),
        new CalibrationThreshold("", 0.4),
        new CalibrationThreshold("", 0.6)
    ),
    TEMPORAL( // Unimplemented
        new CalibrationThreshold("", 0.2),
        new CalibrationThreshold("", 0.4),
        new CalibrationThreshold("", 0.6)
    ),
    SPECIAL( // Pico, Quantum, Planck. Until the above are implemented
        new CalibrationThreshold("special.1", 0.01, 1, 1 - 0.2f),
        new CalibrationThreshold("special.2", 0.05, 1, 1 - 0.2f - 0.2f),
        new CalibrationThreshold("special.3", 0.2, 1, 1 - 0.1f - 0.2f - 0.2f)
    );
    // spotless:on

    public final CalibrationThreshold tier1;
    public final CalibrationThreshold tier2;
    public final CalibrationThreshold tier3;

    CircuitCalibration(CalibrationThreshold tier1, CalibrationThreshold tier2, CalibrationThreshold tier3) {
        this.tier1 = tier1;
        this.tier2 = tier2;
        this.tier3 = tier3;
        this.tier1.calibrationType = this;
        this.tier2.calibrationType = this;
        this.tier3.calibrationType = this;
    }

    /** Returns {@code null} for a complex without a threshold, and then each threshold of the calibrations. */
    public static List<CalibrationThreshold> listThresholds() {
        final List<CalibrationThreshold> thresholds = new ArrayList<>();
        thresholds.add(null);
        for (CircuitCalibration type : List.of(PRIMITIVE, CRYSTAL, WETWARE, BIO, OPTICAL, SPECIAL)) {
            Collections.addAll(thresholds, type.tier1, type.tier2, type.tier3);
        }
        return thresholds;
    }

    public static class CalibrationThreshold {

        public static final CalibrationThreshold EMPTY = new CalibrationThreshold("", 0);

        public final String title;
        public final double percentage;
        public final float euMultiplier;
        /** Multiplies only the duration of recipes with {@link #calibrationType}. */
        public final float durationMultiplier;
        public CircuitCalibration calibrationType;

        public CalibrationThreshold(String title, double percentage) {
            this(title, percentage, 1, 1);
        }

        /** Each multiplier includes the multipliers of the lower thresholds of the calibration. */
        public CalibrationThreshold(String title, double percentage, float euMultiplier, float durationMultiplier) {
            this.title = "GT5U.gui.text.nac.title." + title;
            this.percentage = percentage;
            this.euMultiplier = euMultiplier;
            this.durationMultiplier = durationMultiplier;
        }
    }

    public static CalibrationThreshold getCurrentCalibration(MTENanochipAssemblyComplex nac) {
        for (CircuitCalibration type : CircuitCalibration.values()) {
            if (type == CircuitCalibration.NONE) continue;
            double percentage = (double) nac.getTotalCircuit(type) / CALIBRATION_MAX;
            if (percentage >= type.tier3.percentage) return type.tier3;
        }
        for (CircuitCalibration type : CircuitCalibration.values()) {
            if (type == CircuitCalibration.NONE) continue;
            double percentage = (double) nac.getTotalCircuit(type) / CALIBRATION_MAX;
            if (percentage >= type.tier2.percentage) return type.tier2;
        }
        for (CircuitCalibration type : CircuitCalibration.values()) {
            if (type == CircuitCalibration.NONE) continue;
            double percentage = (double) nac.getTotalCircuit(type) / CALIBRATION_MAX;
            if (percentage >= type.tier1.percentage) return type.tier1;
        }
        return null;
    }
}
