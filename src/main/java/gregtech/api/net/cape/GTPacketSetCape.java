package gregtech.api.net.cape;

import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.INetHandler;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.IBlockAccess;

import com.google.common.io.ByteArrayDataInput;

import cpw.mods.fml.common.network.ByteBufUtils;
import gregtech.api.enums.GTValues;
import gregtech.api.net.GTPacket;
import gregtech.api.net.GTPacketTypes;
import gregtech.common.GTCapesLoader;
import io.netty.buffer.ByteBuf;

/**
 * Sent from client to server, informing it about the player's cape choice. The choice is verified.
 */
@ParametersAreNonnullByDefault
public class GTPacketSetCape extends GTPacket {

    private String cape;
    private boolean announce;
    private EntityPlayerMP player;

    public GTPacketSetCape() {}

    public GTPacketSetCape(String cape) {
        this(cape, false);
    }

    public GTPacketSetCape(String cape, boolean announce) {
        this.cape = cape;
        this.announce = announce;
    }

    @Override
    public byte getPacketID() {
        return GTPacketTypes.SET_CAPE.id;
    }

    @Override
    public void encode(ByteBuf buffer) {
        ByteBufUtils.writeUTF8String(buffer, this.cape);
        buffer.writeBoolean(this.announce);
    }

    @Override
    public GTPacket decode(ByteArrayDataInput buffer) {
        return new GTPacketSetCape(readUTF8String(buffer), buffer.readBoolean());
    }

    // executed on the server
    @Override
    public void process(IBlockAccess world) {
        String resolved = GTCapesLoader.resolve(this.player, this.cape);
        if (resolved == null) {
            this.player.addChatMessage(
                new ChatComponentTranslation("GT5U.chat.cape.locked", this.cape)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED)));
            return;
        }

        if (this.announce && resolved.equals(GTCapesLoader.getSelectedCape(this.player))) {
            resolved = "cape_mc";
        }

        GTCapesLoader.setSelectedCape(this.player, resolved);
        GTValues.NW.sendToAll(new GTPacketBroadcastCapes(this.player.getUniqueID(), resolved));
        if (this.announce) {
            this.player.addChatMessage(
                ("cape_mc".equals(resolved) ? new ChatComponentTranslation("GT5U.chat.cape.removed")
                    : new ChatComponentTranslation("GT5U.chat.cape.now_wearing", GTCapesLoader.shortName(resolved)))
                        .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)));
        }
    }

    @Override
    public void setINetHandler(INetHandler handler) {
        if (handler instanceof NetHandlerPlayServer handlerPlayServer) {
            this.player = handlerPlayServer.playerEntity;
        }
    }
}
