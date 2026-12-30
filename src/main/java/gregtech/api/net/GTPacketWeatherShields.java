package gregtech.api.net;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.google.common.io.ByteArrayDataInput;

import gregtech.api.util.ClientWeatherShields;
import gregtech.api.util.WeatherShieldField.Area;
import io.netty.buffer.ByteBuf;

public final class GTPacketWeatherShields extends GTPacket implements IClientboundPacket {

    private final int dimension;
    private final List<Area> areas;

    public GTPacketWeatherShields() {
        this(0, List.of());
    }

    public GTPacketWeatherShields(int dimension, List<Area> areas) {
        this.dimension = dimension;
        this.areas = areas;
    }

    @Override
    public void encode(ByteBuf out) {
        out.writeInt(dimension)
            .writeInt(areas.size());
        for (Area area : areas) out.writeInt(area.x())
            .writeInt(area.y())
            .writeInt(area.z())
            .writeShort(area.radius())
            .writeByte(area.previewBase());
    }

    @Override
    public GTPacket decode(ByteArrayDataInput in) {
        int dimension = in.readInt();
        int count = in.readInt();
        List<Area> areas = new ArrayList<>();
        for (int i = 0; i < count; i++) areas
            .add(new Area(in.readInt(), in.readInt(), in.readInt(), in.readUnsignedShort(), in.readUnsignedByte()));
        return new GTPacketWeatherShields(dimension, areas);
    }

    @Override
    public void process(IBlockAccess access) {
        if (access instanceof World world && world.isRemote && world.provider.dimensionId == dimension)
            ClientWeatherShields.get()
                .update(world, areas);
    }

    @Override
    public byte getPacketID() {
        return GTPacketTypes.WEATHER_SHIELDS.id;
    }
}
