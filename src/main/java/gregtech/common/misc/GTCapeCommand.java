package gregtech.common.misc;

import java.util.ArrayList;
import java.util.List;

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
        return "/cape <name|remove>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length != 1) {
            return null;
        }
        List<String> names = new ArrayList<>();
        for (String cape : GTCapesClientHandler
            .sortedCapes(GTCapesLoader.getAvailableCapes(Minecraft.getMinecraft().thePlayer))) {
            names.add(GTCapesLoader.shortName(cape));
        }
        names.add("remove");
        return getListOfStringsFromIterableMatchingLastWord(args, names);
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 0) {
            String current = Client.preference.selectedCape;
            sender.addChatMessage(
                "cape_mc".equals(current) ? new ChatComponentTranslation("GT5U.chat.cape.current_none")
                    : new ChatComponentTranslation("GT5U.chat.cape.current", GTCapesLoader.shortName(current)));
            GTValues.NW.sendToServer(new GTPacketListCapes());
            return;
        }
        String cape = "remove".equalsIgnoreCase(args[0]) ? "cape_mc" : args[0];
        GTValues.NW.sendToServer(new GTPacketSetCape(cape, true));
    }
}
