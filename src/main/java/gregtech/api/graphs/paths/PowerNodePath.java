package gregtech.api.graphs.paths;

import net.minecraft.server.MinecraftServer;

import gregtech.api.enums.TickTime;
import gregtech.api.metatileentity.BaseMetaPipeEntity;
import gregtech.api.metatileentity.MetaPipeEntity;
import gregtech.api.metatileentity.implementations.MTECable;

// path for cables
// all calculations like amp and voltage happens here
public class PowerNodePath extends NodePath {

    long mMaxAmps;
    long mAmps = 0;
    long mLoss;
    long mVoltage = 0;
    long mMaxVoltage;
    int mTick = 0;
    boolean mCountUp = true;

    // Retained for legacy addAmps callers; recursive transfers pass their own voltage explicitly.
    private long mCurrentVoltageAfterLoss = 0;

    // One shared ring of recent ticks: every transfer updates these on every segment, separate counters are slower.
    private static final int STATS_PERIOD = TickTime.SECOND;
    private final int[] statTicks = new int[STATS_PERIOD + 1];
    private final long[] voltageStats = new long[STATS_PERIOD + 1];
    private final long[] amperageStats = new long[STATS_PERIOD + 1];
    private final long[] energyStats = new long[STATS_PERIOD + 1];
    private int statIndex = 0;

    public PowerNodePath(MetaPipeEntity[] aCables) {
        super(aCables);
    }

    public long getLoss() {
        return mLoss;
    }

    public void applyVoltage(long aVoltage, boolean aCountUp) {

        mCurrentVoltageAfterLoss = Math.max(aVoltage - mLoss, 0);

        int tNewTime = getServerTick();
        if (mCurrentVoltageAfterLoss != 0) {
            advanceStats(tNewTime);
            // a voltage does not add up when several packets go through in the same tick, unlike amps
            voltageStats[statIndex] = Math.max(voltageStats[statIndex], mCurrentVoltageAfterLoss);
        }
        if (mTick != tNewTime) {
            reset(tNewTime - mTick);
            mTick = tNewTime;
            this.mVoltage = aVoltage;
            this.mCountUp = aCountUp;
        } else if (this.mCountUp != aCountUp && (aVoltage - mLoss) > this.mVoltage || aVoltage > this.mVoltage) {
            this.mCountUp = aCountUp;
            this.mVoltage = aVoltage;
        }
        if (aVoltage > mMaxVoltage) {
            lock.addTileEntity(null);
            for (MetaPipeEntity tCable : mPipes) {
                if (((MTECable) tCable).mVoltage < this.mVoltage) {
                    BaseMetaPipeEntity tBaseCable = (BaseMetaPipeEntity) tCable.getBaseMetaTileEntity();
                    if (tBaseCable != null) {
                        tBaseCable.setToFire();
                    }
                }
            }
        }
    }

    private static int getServerTick() {
        return MinecraftServer.getServer()
            .getTickCounter();
    }

    private void advanceStats(int tick) {
        if (tick == statTicks[statIndex]) return;
        statIndex = (statIndex + 1) % statTicks.length;
        statTicks[statIndex] = tick;
        voltageStats[statIndex] = 0;
        amperageStats[statIndex] = 0;
        energyStats[statIndex] = 0;
    }

    private long getLast(long[] stats) {
        final int lastTick = getServerTick() - 1;
        if (statTicks[statIndex] == lastTick) return stats[statIndex];

        final int previous = (statIndex + statTicks.length - 1) % statTicks.length;
        return statTicks[previous] == lastTick ? stats[previous] : 0;
    }

    private double getAverage(long[] stats) {
        final int currentTick = getServerTick();
        long sum = 0;
        for (int i = 0; i < stats.length; i++) {
            if (statTicks[i] >= currentTick - STATS_PERIOD && statTicks[i] < currentTick) sum += stats[i];
        }
        return sum / (double) STATS_PERIOD;
    }

    private void reset(int aTimePassed) {
        if (aTimePassed < 0 || aTimePassed > 100) {
            mAmps = 0;
            return;
        }
        mAmps = Math.max(0, mAmps - (mMaxAmps * aTimePassed));
    }

    public void addAmps(long aAmps) {
        addAmps(aAmps, mCurrentVoltageAfterLoss);
    }

    public void addAmps(long aAmps, long aVoltageAfterLoss) {

        if (aAmps != 0) {
            advanceStats(getServerTick());
            amperageStats[statIndex] += aAmps;
            energyStats[statIndex] += aAmps * Math.max(aVoltageAfterLoss, 0);
        }

        this.mAmps += aAmps;
        if (this.mAmps > mMaxAmps * 40) {
            lock.addTileEntity(null);
            for (MetaPipeEntity tCable : mPipes) {
                if (((MTECable) tCable).mAmperage * 40 < this.mAmps) {
                    BaseMetaPipeEntity tBaseCable = (BaseMetaPipeEntity) tCable.getBaseMetaTileEntity();
                    if (tBaseCable != null) {
                        tBaseCable.setToFire();
                    }
                }
            }
        }
    }

    public long getAmperage() {
        return getLast(amperageStats);
    }

    public long getMaxAmperage() {
        return mMaxAmps;
    }

    public double getAvgAmperage() {
        return getAverage(amperageStats);
    }

    /**
     * @return the highest voltage that went through on the previous tick, after the loss of the whole path segment
     */
    public long getVoltage() {
        return getLast(voltageStats);
    }

    public long getMaxVoltage() {
        return mMaxVoltage;
    }

    public double getAvgVoltage() {
        return getAverage(voltageStats);
    }

    /**
     * @return the energy that went through on the previous tick, in EU/t
     */
    public long getEnergy() {
        return getLast(energyStats);
    }

    /**
     * @return the energy that went through, averaged over the last 20 ticks, in EU/t
     */
    public double getAvgEnergy() {
        return getAverage(energyStats);
    }

    /**
     * @return a consistent snapshot of what this path carries, for the Portable Scanner and Waila. Performs no
     *         mutation, so it is safe to call on every Waila poll.
     */
    public CableReadout getReadout() {
        final long maxVoltageAfterLoss = Math.max(0, mMaxVoltage - mLoss);
        return new CableReadout(
            getAmperage(),
            mMaxAmps,
            getVoltage(),
            maxVoltageAfterLoss,
            getEnergy(),
            maxVoltageAfterLoss * mMaxAmps,
            getAvgAmperage(),
            getAvgEnergy());
    }

    @Override
    protected void processPipes() {
        super.processPipes();
        mMaxAmps = Integer.MAX_VALUE;
        mMaxVoltage = Integer.MAX_VALUE;
        mLoss = 0;
        for (MetaPipeEntity tCable : mPipes) {
            if (tCable instanceof MTECable) {
                mMaxAmps = Math.min(((MTECable) tCable).mAmperage, mMaxAmps);
                mLoss += ((MTECable) tCable).mCableLossPerMeter;
                mMaxVoltage = Math.min(((MTECable) tCable).mVoltage, mMaxVoltage);
            }
        }
    }
}
