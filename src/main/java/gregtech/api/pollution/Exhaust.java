package gregtech.api.pollution;

import java.util.function.ObjLongConsumer;

import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants.NBT;

import com.gtnewhorizons.pvnrt.Gas;
import com.gtnewhorizons.pvnrt.GasRegistry;
import com.gtnewhorizons.pvnrt.registry.IRegistryKey;
import com.gtnewhorizons.pvnrt.registry.ObjectName;

import gregtech.common.pollution.PollutionConfig;
import it.unimi.dsi.fastutil.objects.Reference2LongMap;
import it.unimi.dsi.fastutil.objects.Reference2LongOpenHashMap;

@ParametersAreNonnullByDefault
public final class Exhaust {

    public static final Exhaust NONE = new Exhaust(new Reference2LongOpenHashMap<>());

    private final Reference2LongOpenHashMap<Gas> micromoles;

    private Exhaust(Reference2LongOpenHashMap<Gas> micromoles) {
        this.micromoles = micromoles;
    }

    public static Exhaust of(Gas gas, long micromoles) {
        return builder().add(gas, micromoles)
            .build();
    }

    public static Exhaust ofLiters(Gas gas, long liters) {
        return of(gas, Math.round(liters * PollutionConfig.pvnrtMicromolesPerLiter));
    }

    public static double toLiters(long micromoles) {
        return micromoles / PollutionConfig.pvnrtMicromolesPerLiter;
    }

    public static Builder builder() {
        return new Builder();
    }

    public boolean isEmpty() {
        return micromoles.isEmpty();
    }

    public long getMicromoles(Gas gas) {
        return micromoles.getLong(gas);
    }

    public void forEach(ObjLongConsumer<Gas> action) {
        for (Reference2LongMap.Entry<Gas> entry : micromoles.reference2LongEntrySet()) {
            action.accept(entry.getKey(), entry.getLongValue());
        }
    }

    public Exhaust scaled(double factor) {
        Builder builder = new Builder();
        forEach((gas, amount) -> builder.add(gas, Math.round(amount * factor)));
        return builder.build();
    }

    public Exhaust minus(Exhaust other) {
        if (other.isEmpty()) return this;
        Builder builder = new Builder();
        forEach((gas, amount) -> builder.add(gas, Math.max(0, amount - other.getMicromoles(gas))));
        return builder.build();
    }

    public Exhaust plus(Exhaust other) {
        if (other.isEmpty()) return this;
        if (isEmpty()) return other;
        Builder builder = new Builder();
        forEach(builder::add);
        other.forEach(builder::add);
        return builder.build();
    }

    public NBTTagList writeToNBT() {
        NBTTagList list = new NBTTagList();
        forEach((gas, amount) -> {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setString(
                "gas",
                gas.getId()
                    .toString());
            tag.setLong("micromoles", amount);
            list.appendTag(tag);
        });
        return list;
    }

    public static Exhaust readFromNBT(NBTTagCompound parent, String key) {
        NBTTagList list = parent.getTagList(key, NBT.TAG_COMPOUND);
        Builder builder = new Builder();
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound tag = list.getCompoundTagAt(i);
            ObjectName id = ObjectName.parse(tag.getString("gas"));
            IRegistryKey<Gas> gas = id == null ? null : GasRegistry.INSTANCE.getKey(id);
            if (gas != null) builder.add(gas.getObject(), tag.getLong("micromoles"));
        }
        return builder.build();
    }

    public static final class Builder {

        private final Reference2LongOpenHashMap<Gas> micromoles = new Reference2LongOpenHashMap<>();

        private Builder() {}

        public Builder add(Gas gas, long micromoles) {
            if (micromoles > 0) this.micromoles.addTo(gas, micromoles);
            return this;
        }

        public Exhaust build() {
            return micromoles.isEmpty() ? NONE : new Exhaust(micromoles.clone());
        }
    }
}
