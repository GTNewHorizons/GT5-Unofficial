package gregtech.api.pollution.effect;

import net.minecraft.world.World;

import gregtech.api.pollution.PollutionType;

public final class StatEffect extends PollutionEffect<StatEffect.Target> {

    private final Stat stat;

    public StatEffect(PollutionType type, Sampler<? super Target> sampler, Stat stat, Response response) {
        super(type, sampler, response);
        this.stat = stat;
    }

    @Override
    protected void apply(Target target, double strength) {
        target.modifiers.multiply(stat, strength);
    }

    public Stat getStat() {
        return stat;
    }

    public static final class Target implements PollutionLocation {

        private final World world;
        private final int x, y, z;
        private final Modifiers.Builder modifiers = new Modifiers.Builder();

        Target(World world, int x, int y, int z) {
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Override
        public World getWorld() {
            return world;
        }

        @Override
        public int getX() {
            return x;
        }

        @Override
        public int getY() {
            return y;
        }

        @Override
        public int getZ() {
            return z;
        }

        Modifiers build() {
            return modifiers.build();
        }
    }
}
