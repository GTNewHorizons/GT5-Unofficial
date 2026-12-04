package gregtech.common.misc;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentTranslation;

import gregtech.api.enums.GTValues;
import gregtech.api.net.cape.GTPacketListCapes;
import gregtech.api.net.cape.GTPacketSetCape;
import gregtech.client.GTCapesClientHandler;
import gregtech.common.GTCapesLoader;
import gregtech.common.config.Client;

public class GTCapeCommand extends CommandBase {

    @Override
    public String getCommandName() {
        return "cape";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/cape <cape name|list|remove>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            List<String> options = new ArrayList<>(
                GTCapesClientHandler
                    .sortedCapes(GTCapesLoader.getAvailableCapes(Minecraft.getMinecraft().thePlayer)));
            options.add("list");
            options.add("remove");
            return getListOfStringsFromIterableMatchingLastWord(args, options);
        }
        return null;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 0) {
            String current = Client.preference.selectedCape;
            sender.addChatMessage(
                "cape_mc".equals(current) ? new ChatComponentTranslation("GT5U.chat.cape.current_none")
                    : new ChatComponentTranslation("GT5U.chat.cape.current", current));
            sender.addChatMessage(new ChatComponentTranslation("commands.generic.usage", this.getCommandUsage(sender)));
            GTValues.NW.sendToServer(new GTPacketListCapes());
            return;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "list" -> GTValues.NW.sendToServer(new GTPacketListCapes());
            case "remove" -> GTValues.NW.sendToServer(new GTPacketSetCape("cape_mc", true));
            default -> GTValues.NW.sendToServer(new GTPacketSetCape(args[0], true));
        }
    }
}
