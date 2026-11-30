package gregtech.api.pollution.effect;

import net.minecraft.util.StatCollector;

public class Stat {

    private final String id;
    private final boolean higherIsBetter;

    protected Stat(String id, boolean higherIsBetter) {
        this.id = id;
        this.higherIsBetter = higherIsBetter;
    }

    public static Stat higherIsBetter(String id) {
        return new Stat(id, true);
    }

    public static Stat lowerIsBetter(String id) {
        return new Stat(id, false);
    }

    public String getId() {
        return id;
    }

    public boolean isBeneficial(double multiplier) {
        return higherIsBetter ? multiplier > 1 : multiplier < 1;
    }

    public String getUnlocalizedName() {
        return "GT5U.pollution.stat." + id;
    }

    public String getLocalizedName() {
        return StatCollector.translateToLocal(getUnlocalizedName());
    }

    @Override
    public String toString() {
        return id;
    }
}
