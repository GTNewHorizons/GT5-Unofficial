package gregtech.common.misc;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static gregtech.common.misc.WirelessNetworkManager.addEUToGlobalEnergyMap;
import static gregtech.common.misc.WirelessNetworkManager.getUserEU;
import static gregtech.common.misc.WirelessNetworkManager.setUserEU;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;

import com.gtnewhorizon.structurelib.StructureLib;

import cpw.mods.fml.relauncher.FMLLaunchHandler;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Mods;
import gregtech.api.enums.TickTime;
import gregtech.api.objects.GTChunkManager;
import gregtech.api.pollution.LegacyChunkPollutionType;
import gregtech.api.pollution.PollutionType;
import gregtech.api.pollution.PollutionTypes;
import gregtech.api.util.FakeCleanroom;
import gregtech.api.util.GTMusicSystem;
import gregtech.commands.GTBaseCommand;
import gregtech.common.GTWorldgenerator;
import gregtech.common.misc.spaceprojects.SpaceProjectManager;

public final class GTMiscCommand extends GTBaseCommand {

    private static final List<String> GLOBAL_ENERGY_COMMANDS = Arrays
        .asList("global_energy_set", "global_energy_add", "global_energy_join", "global_energy_display");

    private static final int CHUNK_SIZE = 16;
    private static final int DEFAULT_HEAT_SOURCE_SECONDS = 300;
    private static final int HEAT_MAP_STEP = 4;
    private static final int MAP_RADIUS_IN_CELLS = 4;

    public GTMiscCommand() {
        super("gt");
    }

    @Override
    public String getCommandName() {
        return Mods.ModIDs.GREG_TECH;
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "Usage: gt <chunks|cleanroom_bypass|dump_music_durations|global_energy_add|global_energy_display|global_energy_join|global_energy_set|oregenpattern|pollution|toggle>";
    }

    // spotless:off
    @Override
    protected List<IChatComponent> getHelpMessages() {
        final List<IChatComponent> list = new ArrayList<>();
        list.add(new ChatComponentText("Usage: gt <chunks|cleanroom_bypass|dump_music_durations|global_energy_add|global_energy_display|global_energy_join|global_energy_set|oregenpattern|pollution|toggle>"));
        list.add(new ChatComponentText("\"chunks\" - print a list of the force loaded chunks"));
        list.add(new ChatComponentText("\"cleanroom_bypass <on|off|status> <all|cleanroom|lowgrav>\" - Bypass cleanroom and/or low-grav requirements"));
        list.add(new ChatComponentText("\"dump_music_durations\" - dumps soundmeta/durations.json for all registered records in the game to the log. Client-only"));
        list.add(new ChatComponentText("\"oregenpattern [set <pattern> [confirm]]\" - show the ore vein pattern of this world, or override it"));
        list.add(new ChatComponentText("\"pollution [here|air <amount>|air set <amount>|heat <strength> <radius> [seconds]|map [type] [step]]\" - read, add or map pollution around you"));
        list.add(new ChatComponentText("\"toggle D1\" - toggles general.Debug (D1)"));
        list.add(new ChatComponentText("\"toggle D2\" - toggles general.Debug2 (D2)"));
        list.add(new ChatComponentText("\"toggle debugChunkloaders\" - toggles chunkloaders debug"));
        list.add(new ChatComponentText("\"toggle debugCleanroom\" - toggles cleanroom debug log"));
        list.add(new ChatComponentText("\"toggle debugDriller\" - toggles oil drill debug log"));
        list.add(new ChatComponentText("\"toggle debugBlockMiner\" - Possible issues with miners"));
        list.add(new ChatComponentText("\"toggle debugBlockPump\" - Possible issues with pumps"));
        list.add(new ChatComponentText("\"toggle debugEntityCramming\" - How long it takes and how many entities it finds"));
        list.add(new ChatComponentText("\"toggle debugMulti\" - toggles structurelib debug"));
        list.add(new ChatComponentText("\"toggle debugOrevein\" - toggles worldgen ore vein debug"));
        list.add(new ChatComponentText("\"toggle debugSmallOres\" - toggles worldgen small vein debug"));
        list.add(new ChatComponentText("\"toggle debugStones\" - toggles worldgen stones debug"));
        list.add(new ChatComponentText("\"toggle debugWorldGen\" - toggles generic worldgen debug"));
        list.add(new ChatComponentText(EnumChatFormatting.GOLD + " --- Global wireless EU controls ---"));
        list.add(new ChatComponentText("Allows you to set the amount of EU in a users wireless network."));
        list.add(new ChatComponentText("Usage:" + EnumChatFormatting.RED + " global_energy_set " + EnumChatFormatting.BLUE + "[Name] " + EnumChatFormatting.LIGHT_PURPLE + "[EU]"));
        list.add(new ChatComponentText("Allows you to add EU to a users wireless network. Also accepts negative numbers."));
        list.add(new ChatComponentText("Usage:" + EnumChatFormatting.RED + " global_energy_add " + EnumChatFormatting.BLUE + "[Name] " + EnumChatFormatting.LIGHT_PURPLE + "[EU]"));
        list.add(new ChatComponentText("Allows you to join two users together into one network. Can be undone by writing the users name twice."));
        list.add(new ChatComponentText("Usage:" + EnumChatFormatting.RED + " global_energy_join " + EnumChatFormatting.BLUE + "[User joining] [User to join]"));
        list.add(new ChatComponentText("Shows the amount of EU in a users energy network."));
        list.add(new ChatComponentText("Usage:" + EnumChatFormatting.RED + " global_energy_display " + EnumChatFormatting.BLUE + "[Name]"));
        return list;
    }
    // spotless:on

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(
                args,
                "chunks",
                "cleanroom_bypass",
                "dump_music_durations",
                "global_energy_add",
                "global_energy_display",
                "global_energy_join",
                "global_energy_set",
                "oregenpattern",
                "pollution",
                "toggle");
        } else if (args.length == 2) {
            if (args[0].equals("toggle")) {
                return getListOfStringsMatchingLastWord(
                    args,
                    "D1",
                    "D2",
                    "debugBlockMiner",
                    "debugBlockPump",
                    "debugChunkloaders",
                    "debugCleanroom",
                    "debugDriller",
                    "debugEntityCramming",
                    "debugMulti",
                    "debugOrevein",
                    "debugSmallOres",
                    "debugStones",
                    "debugWorldData",
                    "debugWorldGen");
            }
            if (args[0].equals("cleanroom_bypass")) {
                return getListOfStringsMatchingLastWord(args, "on", "off", "status");
            }
            if (args[0].equals("oregenpattern")) {
                return getListOfStringsMatchingLastWord(args, "set");
            }
            if (args[0].equals("pollution")) {
                return getListOfStringsMatchingLastWord(args, "here", "air", "heat", "map");
            }
            if (GLOBAL_ENERGY_COMMANDS.contains(args[0])) {
                // 1st username of wireless network commands
                return getListOfStringsMatchingLastWord(args, getAllUsernames());
            }
        } else if (args.length == 3) {
            if (args[0].equals("global_energy_join")) {
                // 2nd username of join command
                return getListOfStringsMatchingLastWord(args, getAllUsernames());
            }
            if (args[0].equals("cleanroom_bypass")) {
                return getListOfStringsMatchingLastWord(args, "all", "cleanroom", "lowgrav");
            }
            if (args[0].equals("oregenpattern") && args[1].equals("set")) {
                return getListOfStringsMatchingLastWord(args, patternNames());
            }
            if (args[0].equals("pollution") && args[1].equals("map")) {
                return getListOfStringsMatchingLastWord(
                    args,
                    PollutionTypes.all()
                        .stream()
                        .map(PollutionType::getId)
                        .toArray(String[]::new));
            }
        }

        return Collections.emptyList();
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return index == 1 && GLOBAL_ENERGY_COMMANDS.contains(args[0])
            || index == 2 && args[0].equals("global_energy_join");
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length < 1) {
            this.sendHelpMessage(sender);
            return;
        }
        switch (args[0]) {
            case "chunks" -> this.processChunksCommand(sender);
            case "cleanroom_bypass" -> this.processCleanroomBypassCommand(sender, args);
            case "dump_music_durations" -> this.processDumpMusicDurationsCommand(sender);
            case "oregenpattern" -> this.processOregenPatternCommand(sender, args);
            case "pollution" -> this.processPollutionCommand(sender, args);
            case "global_energy_add" -> this.processGlobalEnergyAddCommand(sender, args);
            case "global_energy_display" -> this.processGlobalEnergyDisplayCommand(sender, args);
            case "global_energy_join" -> this.processGlobalEnergyJoinCommand(sender, args);
            case "global_energy_set" -> this.processGlobalEnergySetCommand(sender, args);
            case "toggle" -> this.processToggleCommand(sender, args);
            default -> {
                sendChatToPlayer(sender, EnumChatFormatting.RED + "Invalid command/syntax detected.");
                sendHelpMessage(sender);
            }
        }
    }

    private void processToggleCommand(ICommandSender sender, String[] args) {
        if (args.length < 2) {
            sendHelpMessage(sender);
            return;
        }
        if ("debugMulti".equals(args[1])) {
            StructureLib.DEBUG_MODE = !StructureLib.DEBUG_MODE;
            sendChatToPlayer(sender, args[1] + " = " + StructureLib.DEBUG_MODE);
            return;
        }
        try {
            Field field = GTValues.class.getDeclaredField(args[1]);
            if (field.getType() != boolean.class) {
                sendChatToPlayer(sender, "Wrong variable: " + args[1]);
                return;
            }
            boolean b = !field.getBoolean(null);
            field.setBoolean(null, b);
            sendChatToPlayer(sender, args[1] + " = " + b);
        } catch (Exception e) {
            sendChatToPlayer(sender, "No such variable: " + args[0]);
        }
    }

    private void processCleanroomBypassCommand(ICommandSender sender, String[] args) {
        if (args.length < 2) {
            sendChatToPlayer(
                sender,
                EnumChatFormatting.RED + "Usage: gt cleanroom_bypass <on|off|status> <all|cleanroom|lowgrav>");
            return;
        }
        String act = args[1].toLowerCase();
        String spec = (args.length >= 3 ? args[2] : "all").toLowerCase();
        switch (act) {
            case "status":
                break;

            case "on":
                switch (spec) {
                    case "all" -> {
                        FakeCleanroom.CLEANROOM_BYPASS = true;
                        FakeCleanroom.LOWGRAV_BYPASS = true;
                    }
                    case "cleanroom" -> FakeCleanroom.CLEANROOM_BYPASS = true;
                    case "lowgrav" -> FakeCleanroom.LOWGRAV_BYPASS = true;
                }
                break;

            case "off":
                switch (spec) {
                    case "all" -> {
                        FakeCleanroom.CLEANROOM_BYPASS = false;
                        FakeCleanroom.LOWGRAV_BYPASS = false;
                    }
                    case "cleanroom" -> FakeCleanroom.CLEANROOM_BYPASS = false;
                    case "lowgrav" -> FakeCleanroom.LOWGRAV_BYPASS = false;
                }
                break;
        }
        sendChatToPlayer(
            sender,
            EnumChatFormatting.YELLOW + "Cleanroom Bypass: "
                + (FakeCleanroom.CLEANROOM_BYPASS ? EnumChatFormatting.GREEN + "Enabled"
                    : EnumChatFormatting.RED + "Disabled")
                + EnumChatFormatting.YELLOW
                + " & LowGrav Bypass: "
                + (FakeCleanroom.LOWGRAV_BYPASS ? EnumChatFormatting.GREEN + "Enabled"
                    : EnumChatFormatting.RED + "Disabled"));
    }

    private void processChunksCommand(ICommandSender sender) {
        GTChunkManager.printTickets();
        sendChatToPlayer(sender, "Forced chunks logged to GregTech.log");
    }

    private void processPollutionCommand(ICommandSender sender, String[] args) {
        String action = args.length >= 2 ? args[1] : "here";
        switch (action) {
            case "here" -> showPollutionHere(sender);
            case "air" -> changeAirPollution(sender, args);
            case "heat" -> placeHeatSource(sender, args);
            case "map" -> showPollutionMap(sender, args);
            default -> sendChatToPlayer(sender, "Usage: gt pollution [here|air|heat|map]");
        }
    }

    private void showPollutionHere(ICommandSender sender) {
        ChunkCoordinates pos = sender.getPlayerCoordinates();
        World world = sender.getEntityWorld();
        for (PollutionType type : PollutionTypes.all()) {
            double value = type.getValue(world, pos.posX, pos.posY, pos.posZ);
            sendChatToPlayer(sender, type.getId() + ": " + String.format("%.1f", value));
        }
    }

    private void changeAirPollution(ICommandSender sender, String[] args) {
        if (args.length < 3) {
            sendChatToPlayer(sender, "Usage: gt pollution air <amount> | air set <amount>");
            return;
        }
        ChunkCoordinates pos = sender.getPlayerCoordinates();
        World world = sender.getEntityWorld();
        int chunkX = pos.posX >> 4;
        int chunkZ = pos.posZ >> 4;

        boolean isSet = args[2].equals("set") && args.length >= 4;
        if (isSet) {
            PollutionTypes.AIR.set(world, chunkX, chunkZ, parseInt(sender, args[3]));
        } else {
            PollutionTypes.AIR.add(world, chunkX, chunkZ, parseInt(sender, args[2]));
        }

        int amount = PollutionTypes.AIR.get(world, chunkX, chunkZ);
        sendChatToPlayer(sender, String.format("air in chunk %d, %d: %d", chunkX, chunkZ, amount));
    }

    private void placeHeatSource(ICommandSender sender, String[] args) {
        if (args.length < 4) {
            sendChatToPlayer(sender, "Usage: gt pollution heat <strength> <radius> [seconds], strength 0 removes it");
            return;
        }
        ChunkCoordinates pos = sender.getPlayerCoordinates();
        double strength = parseDouble(sender, args[2]);
        int radius = Math.min(parseInt(sender, args[3]), PollutionTypes.HEAT.getMaxRadius());
        int seconds = args.length >= 5 ? parseInt(sender, args[4]) : DEFAULT_HEAT_SOURCE_SECONDS;

        PollutionTypes.HEAT
            .emit(sender.getEntityWorld(), pos.posX, pos.posY, pos.posZ, strength, radius, seconds * TickTime.SECOND);

        if (strength == 0) {
            sendChatToPlayer(sender, "Heat source removed");
        } else {
            sendChatToPlayer(
                sender,
                String.format(
                    "Heat source %.1f K, radius %d, for %d s at %d %d %d",
                    strength,
                    radius,
                    seconds,
                    pos.posX,
                    pos.posY,
                    pos.posZ));
        }
    }

    private void showPollutionMap(ICommandSender sender, String[] args) {
        PollutionType type = PollutionTypes.get(args.length >= 3 ? args[2] : PollutionTypes.HEAT.getId());
        if (type == null) {
            sendChatToPlayer(sender, "Unknown pollution type");
            return;
        }
        int step = args.length >= 4 ? parseIntWithMin(sender, args[3], 1) : defaultMapStep(type);
        ChunkCoordinates pos = sender.getPlayerCoordinates();
        World world = sender.getEntityWorld();

        sendChatToPlayer(sender, type.getId() + " around you, " + step + " blocks per cell, north up:");
        for (int row = -MAP_RADIUS_IN_CELLS; row <= MAP_RADIUS_IN_CELLS; row++) {
            StringBuilder line = new StringBuilder();
            for (int column = -MAP_RADIUS_IN_CELLS; column <= MAP_RADIUS_IN_CELLS; column++) {
                double value = type.getValue(world, pos.posX + column * step, pos.posY, pos.posZ + row * step);
                boolean isCenter = row == 0 && column == 0;
                line.append(mapCellColor(value, isCenter))
                    .append(String.format("%6.0f", value));
            }
            sendChatToPlayer(sender, line.toString());
        }
    }

    private static int defaultMapStep(PollutionType type) {
        return type instanceof LegacyChunkPollutionType ? CHUNK_SIZE : HEAT_MAP_STEP;
    }

    private static EnumChatFormatting mapCellColor(double value, boolean isCenter) {
        if (isCenter) return EnumChatFormatting.GREEN;
        if (value > 0) return EnumChatFormatting.GOLD;
        if (value < 0) return EnumChatFormatting.AQUA;
        return EnumChatFormatting.DARK_GRAY;
    }

    private static BigInteger parseEU(String eu) {
        if (eu.contains("e")) {
            String[] halves = eu.split("e");

            double scalar = Double.parseDouble(halves[0]);
            int exponent = Integer.parseInt(halves[1]);

            return BigDecimal.valueOf(scalar)
                .multiply(
                    BigDecimal.valueOf(10)
                        .pow(exponent))
                .toBigInteger();
        } else {
            return new BigInteger(eu);
        }
    }

    private void processGlobalEnergyAddCommand(ICommandSender sender, String[] args) {
        String username = args[1];
        String formatted_username = EnumChatFormatting.BLUE + username + EnumChatFormatting.RESET;
        UUID uuid = SpaceProjectManager.getPlayerUUIDFromName(username);

        BigInteger eu = parseEU(args[2]);

        // Usage is /gt global_energy_add username EU

        String EU_string_formatted = EnumChatFormatting.RED + formatNumber(eu) + EnumChatFormatting.RESET;

        if (addEUToGlobalEnergyMap(uuid, eu)) {
            sendChatToPlayer(
                sender,
                "Successfully added " + EU_string_formatted
                    + "EU to the global energy network of "
                    + formatted_username
                    + ".");
        } else {
            sendChatToPlayer(
                sender,
                "Failed to add " + EU_string_formatted
                    + "EU to the global energy map of "
                    + formatted_username
                    + ". Insufficient energy in network.");
        }

        sendChatToPlayer(
            sender,
            formatted_username + " currently has "
                + EnumChatFormatting.RED
                + formatNumber(new BigInteger(getUserEU(uuid).toString()))
                + EnumChatFormatting.RESET
                + "EU in their network.");
    }

    private void processGlobalEnergySetCommand(ICommandSender sender, String[] args) {
        // Usage is /gt global_energy_set username EU

        String username = args[1];
        String formatted_username = EnumChatFormatting.BLUE + username + EnumChatFormatting.RESET;
        UUID uuid = SpaceProjectManager.getPlayerUUIDFromName(username);

        BigInteger eu = parseEU(args[2]);

        if ((eu.compareTo(BigInteger.ZERO)) < 0) {
            sendChatToPlayer(sender, "Cannot set a users energy network to a negative value.");
            return;
        }

        setUserEU(uuid, eu);

        sendChatToPlayer(
            sender,
            "Successfully set " + formatted_username
                + "'s global energy network to "
                + EnumChatFormatting.RED
                + formatNumber(eu)
                + EnumChatFormatting.RESET
                + "EU.");
    }

    private void processGlobalEnergyJoinCommand(ICommandSender sender, String[] args) {
        // Usage is /gt global_energy_join username_of_you username_to_join

        String usernameSubject = args[1];
        String usernameTeam = args[2];

        String formattedUsernameSubject = EnumChatFormatting.BLUE + usernameSubject + EnumChatFormatting.RESET;
        String formattedUsernameTeam = EnumChatFormatting.BLUE + usernameTeam + EnumChatFormatting.RESET;

        UUID uuidSubject = SpaceProjectManager.getPlayerUUIDFromName(usernameSubject);
        UUID uuidTeam = SpaceProjectManager.getPlayerUUIDFromName(usernameTeam);

        if (uuidSubject.equals(uuidTeam)) {
            // leave team
            SpaceProjectManager.putInTeam(uuidSubject, uuidSubject);
            sendChatToPlayer(
                sender,
                "User " + formattedUsernameSubject + " has rejoined their own global energy network.");
            return;
        }

        // join other's team

        if (SpaceProjectManager.getLeader(uuidSubject)
            .equals(SpaceProjectManager.getLeader(uuidTeam))) {
            sendChatToPlayer(sender, "They are already in the same network!");
            return;
        }

        SpaceProjectManager.putInTeam(uuidSubject, uuidTeam);

        sendChatToPlayer(sender, "Success! " + formattedUsernameSubject + " has joined " + formattedUsernameTeam + ".");
        sendChatToPlayer(
            sender,
            "To undo this simply join your own network again with /gt global_energy_join " + formattedUsernameSubject
                + " "
                + formattedUsernameSubject
                + ".");
    }

    private void processGlobalEnergyDisplayCommand(ICommandSender sender, String[] args) {
        // Usage is /gt global_energy_display username.

        String username = args[1];
        String formatted_username = EnumChatFormatting.BLUE + username + EnumChatFormatting.RESET;
        UUID userUUID = SpaceProjectManager.getPlayerUUIDFromName(username);

        if (!SpaceProjectManager.isInTeam(userUUID)) {
            sendChatToPlayer(sender, "User " + formatted_username + " has no global energy network.");
            return;
        }
        UUID teamUUID = SpaceProjectManager.getLeader(userUUID);

        sendChatToPlayer(
            sender,
            "User " + formatted_username
                + " has "
                + EnumChatFormatting.RED
                + formatNumber(getUserEU(userUUID))
                + EnumChatFormatting.RESET
                + "EU in their network.");
        if (!userUUID.equals(teamUUID)) sendChatToPlayer(
            sender,
            "User " + formatted_username
                + " is currently in network of "
                + EnumChatFormatting.BLUE
                + SpaceProjectManager.getPlayerNameFromUUID(teamUUID)
                + EnumChatFormatting.RESET
                + ".");
    }

    private static String[] patternNames() {
        return Arrays.stream(GTWorldgenerator.OregenPattern.values())
            .map(Enum::name)
            .toArray(String[]::new);
    }

    private void processOregenPatternCommand(ICommandSender sender, String[] args) {
        if (args.length < 2) {
            sendChatToPlayer(
                sender,
                EnumChatFormatting.YELLOW + "Ore vein pattern: "
                    + EnumChatFormatting.WHITE
                    + GTWorldgenerator.getOregenPattern()
                    + EnumChatFormatting.YELLOW
                    + " ("
                    + GTWorldgenerator.getOregenPatternSource().description
                    + ")");
            // An operator who just set this does not need to be told it looks wrong
            if (GTWorldgenerator.getOregenPattern() == GTWorldgenerator.OregenPattern.AXISSYMMETRICAL
                && GTWorldgenerator.getOregenPatternSource() != GTWorldgenerator.PatternSource.COMMAND) {
                // spotless:off
                sendChatToPlayer(sender, EnumChatFormatting.GRAY + "Worlds created since July 2023 use EQUAL_SPACING. If this one was, the value above is");
                sendChatToPlayer(sender, EnumChatFormatting.GRAY + "wrong and its veins do not sit where prospecting tools report them.");
                // spotless:on
            }
            return;
        }

        if (!"set".equals(args[1])) {
            sendChatToPlayer(sender, EnumChatFormatting.RED + "Usage: gt oregenpattern [set <pattern> [confirm]]");
            return;
        }

        // gt already requires permission level 4, this makes the gate explicit on the destructive branch
        if (sender instanceof EntityPlayerMP && !isOpedPlayer(sender)) {
            sendChatToPlayer(sender, EnumChatFormatting.RED + "You are not allowed to change the ore vein pattern.");
            return;
        }

        if (args.length < 3) {
            sendChatToPlayer(sender, EnumChatFormatting.RED + "Usage: gt oregenpattern set <pattern> [confirm]");
            sendChatToPlayer(sender, EnumChatFormatting.RED + "Valid patterns: " + String.join(", ", patternNames()));
            return;
        }

        final GTWorldgenerator.OregenPattern newPattern;
        try {
            newPattern = GTWorldgenerator.OregenPattern.valueOf(args[2].toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            sendChatToPlayer(sender, EnumChatFormatting.RED + "Unknown ore vein pattern: " + args[2]);
            return;
        }

        final World overworld = DimensionManager.getWorld(0);
        if (overworld == null) {
            sendChatToPlayer(sender, EnumChatFormatting.RED + "The overworld is not loaded, cannot change it now.");
            return;
        }

        final GTWorldgenerator.OregenPattern oldPattern = GTWorldgenerator.getOregenPattern();

        if (args.length < 4 || !"confirm".equals(args[3])) {
            // spotless:off
            sendChatToPlayer(sender, EnumChatFormatting.RED + "This changes where GregTech places ore veins. Read before confirming.");
            sendChatToPlayer(sender, EnumChatFormatting.YELLOW + "Current: " + EnumChatFormatting.WHITE + oldPattern + EnumChatFormatting.YELLOW + " (" + GTWorldgenerator.getOregenPatternSource().description + ")");
            sendChatToPlayer(sender, EnumChatFormatting.YELLOW + "New:     " + EnumChatFormatting.WHITE + newPattern);
            sendChatToPlayer(sender, EnumChatFormatting.GRAY + "Veins that already generated do not move. Chunks generated from now on use the new");
            sendChatToPlayer(sender, EnumChatFormatting.GRAY + "pattern, and prospecting tools report it for the whole world, including the parts");
            sendChatToPlayer(sender, EnumChatFormatting.GRAY + "that were generated with the old one. Only do this if the current value is wrong.");
            sendChatToPlayer(sender, EnumChatFormatting.GREEN + "Run \"/gt oregenpattern set " + newPattern + " confirm\" to apply.");
            // spotless:on
            return;
        }

        if (!GTWorldgenerator.OregenPatternSavedData.overridePattern(overworld, newPattern)) {
            sendChatToPlayer(
                sender,
                EnumChatFormatting.RED
                    + "The stored pattern was written by a newer GregTech and cannot be replaced. See the log.");
            return;
        }

        sendChatToPlayer(
            sender,
            EnumChatFormatting.GREEN + "Ore vein pattern changed from "
                + EnumChatFormatting.WHITE
                + oldPattern
                + EnumChatFormatting.GREEN
                + " to "
                + EnumChatFormatting.WHITE
                + newPattern
                + EnumChatFormatting.GREEN
                + ".");
    }

    private void processDumpMusicDurationsCommand(ICommandSender sender) {
        if (!FMLLaunchHandler.side()
            .isClient()) {
            sendChatToPlayer(sender, EnumChatFormatting.RED + "This command is client-only.");
        }
        GTMusicSystem.ClientSystem.dumpAllRecordDurations();
    }
}
