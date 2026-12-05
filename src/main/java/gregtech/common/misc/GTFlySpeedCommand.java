package gregtech.common.misc;

import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.util.ChatComponentTranslation;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public class GTFlySpeedCommand extends CommandBase {

    private static final float BASE_SPEED = 0.05F;
    private static final float BASE_VERTICAL = 0.15F;
    private static final float MAX_MULTIPLIER = 50.0F;
    private float multiplier = 1.0F;

    @Override
    public String getCommandName() {
        return "flyspeed";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/flyspeed <multiplier|reset>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return true;
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, "reset", "1", "2", "5", "10", "20");
        }
        return null;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length != 1) {
            throw new WrongUsageException(this.getCommandUsage(sender));
        }
        float value;
        if ("reset".equals(args[0].toLowerCase(Locale.ROOT))) {
            value = 1.0F;
        } else {
            try {
                value = Float.parseFloat(args[0]);
            } catch (NumberFormatException e) {
                throw new WrongUsageException(this.getCommandUsage(sender));
            }
            if (value < 1.0F || value > MAX_MULTIPLIER) {
                throw new WrongUsageException("Multiplier must be between 1 and " + (int) MAX_MULTIPLIER);
            }
        }
        this.multiplier = value;
        sender.addChatMessage(new ChatComponentTranslation("GT5U.chat.flyspeed.set", value));
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (this.multiplier <= 1.0F || event.phase != TickEvent.Phase.START) {
            return;
        }
        EntityClientPlayerMP player = Minecraft.getMinecraft().thePlayer;
        if (event.player != player || !player.capabilities.isFlying) {
            return;
        }
        float extra = this.multiplier - 1.0F;
        player.moveFlying(player.moveStrafing, player.moveForward, BASE_SPEED * extra);
        if (player.movementInput.jump) {
            player.motionY += BASE_VERTICAL * extra;
        }
        if (player.movementInput.sneak) {
            player.motionY -= BASE_VERTICAL * extra;
        }
    }
}
