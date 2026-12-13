package gregtech.api.util;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.Constants.NBT;

import com.gtnewhorizon.gtnhlib.item.ItemStackNBT;

import cpw.mods.fml.common.registry.LanguageRegistry;

public final class DataStickDisplay {

    private static final String NAME_KEY = "gt.dataStick.name";
    private static final String NAME_ARGS = "gt.dataStick.nameArgs";
    private static final String PREFIX = "gt.item.tool.data_stick.";

    private DataStickDisplay() {}

    public static ItemStack setName(ItemStack stack, String name, Object... args) {
        NBTTagCompound tag = ItemStackNBT.get(stack);
        tag.setString(NAME_KEY, name);
        if (args.length > 0) {
            NBTTagList arguments = new NBTTagList();
            for (Object arg : args) {
                NBTTagCompound argument = new NBTTagCompound();
                if (arg instanceof ItemStack item) {
                    argument.setTag("item", item.writeToNBT(new NBTTagCompound()));
                } else {
                    argument.setString("text", String.valueOf(arg));
                }
                arguments.appendTag(argument);
            }
            tag.setTag(NAME_ARGS, arguments);
        } else {
            tag.removeTag(NAME_ARGS);
        }
        return stack;
    }

    public static void write(ItemStack stack, NBTTagCompound data, String name, Object... args) {
        replaceData(stack, data);
        setName(stack, name, args);
    }

    public static void replaceData(ItemStack stack, NBTTagCompound data) {
        String customName = getUserName(stack);
        stack.setTagCompound(data);
        if (customName != null) {
            stack.setStackDisplayName(customName);
        }
    }

    public static String getUserName(ItemStack stack) {
        String customName = GTUtility.getStackCustomName(stack);
        return customName != null && getLegacyNameKey(stack.getTagCompound(), customName) == null ? customName : null;
    }

    public static String getLocalizedLegacyName(ItemStack stack, String customName) {
        NBTTagCompound tag = stack.getTagCompound();
        String key = getLegacyNameKey(tag, customName);
        if (key == null) return null;
        if (key.endsWith("_link")) {
            return StatCollector
                .translateToLocalFormatted(PREFIX + key, tag.getInteger("x"), tag.getInteger("y"), tag.getInteger("z"));
        }
        if ("drone_key".equals(key)) {
            return StatCollector.translateToLocalFormatted(PREFIX + key, tag.getString("key"));
        }
        if ("machine_config".equals(key)) {
            return StatCollector.translateToLocalFormatted(
                PREFIX + key,
                StatCollector.translateToLocal(getLegacyHatchKey(tag.getString("type"))));
        }
        return StatCollector.translateToLocal(PREFIX + key);
    }

    private static String getLegacyNameKey(NBTTagCompound tag, String customName) {
        if (tag == null || tag.hasKey(NAME_KEY, NBT.TAG_STRING) || customName == null) return null;
        if (customName.equals(getLegacyLinkName(tag))) {
            return switch (tag.getString("type")) {
                case "CraftingInputBuffer" -> "crafting_link";
                case "PCBFactory" -> "pcb_link";
                case "PurificationPlant" -> "purification_link";
                default -> null;
            };
        }
        String type = tag.getString("type");
        if (type.isEmpty()) type = tag.getString("ggfab.type");
        if ((type.startsWith("hatch.comp-input-bus.tier.") || type.startsWith("hatch.quantum-input-bus.tier."))
            && customName.equals("Output Bus Configuration")) {
            return "output_bus";
        }
        String machine = switch (type) {
            case "nanite-detector" -> "Nanite Tier Detector Hatch";
            case "bec-ionode-controller" -> "Teleportation Node Controller Hatch";
            case "condensate-detector" -> "Bose-Einstein Condensate Detector Hatch";
            default -> null;
        };
        if (machine != null && matchesLegacyTranslation(
            customName,
            getLegacyHatchKey(type),
            machine,
            EnumChatFormatting.RESET.toString(),
            " Config")) {
            return "machine_config";
        }
        return switch (type) {
            case "voidMiner" -> customName.equals("Void Miner Filter Data") ? "void_miner" : null;
            case "linkedinputbus" -> customName.equals("Linked Input Bus configuration") ? "linked_input_bus" : null;
            case "cloudComputationInput" -> customName.equals("Cloud Computation Input") ? "cloud_computation" : null;
            case "outputBusFilter" -> customName.equals("Output Bus Configuration") ? "output_bus" : null;
            case "outputHatchConfig" -> customName.equals("Output Hatch Configuration") ? "output_hatch" : null;
            case "voidBusFilter" -> customName.equals("Void Bus Configuration") ? "void_bus" : null;
            case "AntimatterOutputHatch" -> customName.equals("Antimatter Output Hatch Configuration")
                ? "antimatter_output_hatch"
                : null;
            case "stockingHatch" -> customName.equals("Stocking Input Hatch Configuration") ? "stocking_hatch" : null;
            case "stockingBus" -> customName.equals("Stocking Input Bus Configuration") ? "stocking_bus" : null;
            case "exofoundry" -> customName.equals("Exo-Foundry Data") ? "exo_foundry" : null;
            case "nacSplitter" -> customName.equals("Splitter Rule Data") ? "splitter" : null;
            case "droneDownLink" -> matchesLegacyTranslation(
                customName,
                "GT5U.gui.text.drone_key",
                "Set connection key",
                "",
                ": " + tag.getString("key")) ? "drone_key" : null;
            default -> null;
        };
    }

    private static String getLegacyHatchKey(String type) {
        String hatch = "bec-ionode-controller".equals(type) ? "io-node-controller" : type;
        return "gt.blockmachines.hatch." + hatch + ".name";
    }

    private static boolean matchesLegacyTranslation(String name, String key, String english, String prefix,
        String suffix) {
        if (name.equals(prefix + english + suffix)) return true;
        if (StatCollector.canTranslate(key) && name.equals(prefix + StatCollector.translateToLocal(key) + suffix)) {
            return true;
        }
        String russian = LanguageRegistry.instance()
            .getStringLocalization(key, "ru_RU");
        return !russian.isEmpty() && name.equals(prefix + russian + suffix);
    }

    public static String getName(ItemStack stack) {
        if (stack.hasTagCompound()) {
            NBTTagCompound tag = stack.getTagCompound();
            String key = PREFIX + tag.getString(NAME_KEY);
            if (StatCollector.canTranslate(key)) {
                NBTTagList arguments = tag.getTagList(NAME_ARGS, NBT.TAG_COMPOUND);
                Object[] args = new Object[arguments.tagCount()];
                for (int i = 0; i < args.length; i++) {
                    NBTTagCompound argument = arguments.getCompoundTagAt(i);
                    ItemStack item = argument.hasKey("item", NBT.TAG_COMPOUND)
                        ? ItemStack.loadItemStackFromNBT(argument.getCompoundTag("item"))
                        : null;
                    args[i] = item == null ? argument.getString("text") : item.getDisplayName();
                }
                return StatCollector.translateToLocalFormatted(key, args);
            }
        }
        return StatCollector.translateToLocal(PREFIX + "name");
    }

    static void copyName(NBTTagCompound from, NBTTagCompound to) {
        if (from == null || !from.hasKey(NAME_KEY, NBT.TAG_STRING)) return;
        to.setString(NAME_KEY, from.getString(NAME_KEY));
        if (from.hasKey(NAME_ARGS, NBT.TAG_LIST)) {
            to.setTag(
                NAME_ARGS,
                from.getTagList(NAME_ARGS, NBT.TAG_COMPOUND)
                    .copy());
        }
    }

    private static String getLegacyLinkName(NBTTagCompound tag) {
        if (tag == null || !tag.hasKey("x", NBT.TAG_INT)
            || !tag.hasKey("y", NBT.TAG_INT)
            || !tag.hasKey("z", NBT.TAG_INT)) return null;
        String machine = switch (tag.getString("type")) {
            case "CraftingInputBuffer" -> "Crafting Input Buffer";
            case "PCBFactory" -> "PCB Factory";
            case "PurificationPlant" -> "Purification Plant";
            default -> null;
        };
        return machine == null ? null
            : machine + " Link Data Stick ("
                + tag.getInteger("x")
                + ", "
                + tag.getInteger("y")
                + ", "
                + tag.getInteger("z")
                + ")";
    }
}
