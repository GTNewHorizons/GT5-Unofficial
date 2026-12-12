package gregtech.nei.transfer;

import java.util.function.BooleanSupplier;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ChatComponentTranslation;

import com.cleanroommc.modularui.value.sync.SyncHandler;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;

/**
 * Carries NEI recipe transfer requests from the client to the machine and carries them out on the server.
 * <p>
 * It only exists while the player has the machine GUI open, and it only moves items between that player's inventory
 * and that machine, so a client cannot do anything it could not do by hand.
 */
public class RecipeTransferSyncHandler extends SyncHandler<RecipeTransferSyncHandler> {

    public static final String KEY = "neiRecipeTransfer";
    private static final int TRANSFER = 0;
    private static final int PROCESSED = 1;
    private static final int NO_REPLY = 0;

    private final MTEBasicMachine machine;

    /** Server: the transfer the client waits for, until the machine stops; null if none. */
    private RecipeTransferRequest pending;
    private int pendingId;
    private int pendingCrafts;
    private int idleTicks;

    /** Client: the transfer waited for, and the crafts the machine processed for it, -1 until it stops. */
    private int lastId;
    private volatile int awaitedId = NO_REPLY;
    private volatile int processed = -1;

    public RecipeTransferSyncHandler(MTEBasicMachine machine) {
        this.machine = machine;
        allowC2S();
    }

    @SideOnly(Side.CLIENT)
    void requestTransfer(RecipeTransferRequest request) {
        send(request, NO_REPLY);
    }

    @SideOnly(Side.CLIENT)
    private void send(RecipeTransferRequest request, int id) {
        syncToServer(TRANSFER, buffer -> {
            buffer.writeVarIntToBuffer(id);
            request.write(buffer);
        });
    }

    /**
     * Transfers the request and waits until the machine stops. Called from the NEI autocraft thread.
     *
     * @return crafts the machine processed, 0 if nothing went in or the wait was cancelled
     */
    @SideOnly(Side.CLIENT)
    int transferAndProcess(RecipeTransferRequest request, BooleanSupplier keepWaiting) {
        int id = ++this.lastId;
        // A reply to an earlier transfer, whose wait was cancelled, may still be on its way
        this.awaitedId = id;
        this.processed = -1;
        send(request, id);

        while (this.processed < 0) {
            if (!keepWaiting.getAsBoolean()) return 0;
            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                return 0;
            }
        }

        return this.processed;
    }

    @Override
    public void readOnClient(int id, PacketBuffer buf) {
        if (id != PROCESSED) return;
        int requestId = buf.readVarIntFromBuffer();
        int crafts = buf.readVarIntFromBuffer();
        if (requestId == this.awaitedId) this.processed = crafts;
    }

    @Override
    public void readOnServer(int id, PacketBuffer buf) {
        // Only machines that process recipes; others share this GUI but may have slot rules of their own. A machine
        // broken earlier in the same tick is no longer there to fill.
        if (id != TRANSFER || machine.getRecipeMap() == null || machine.getBaseMetaTileEntity() == null) return;
        int requestId = buf.readVarIntFromBuffer();
        RecipeTransferRequest request = RecipeTransferRequest.read(buf);
        if (request == null) return;

        EntityPlayer player = getSyncManager().getPlayer();
        MachineRecipeTransfer transfer = new MachineRecipeTransfer(machine, player, request);
        switch (transfer.result()
            .outcome()) {
            case TRANSFERRED -> transfer.apply();
            case NO_ROOM_FOR_RETURNED_ITEMS -> player
                .addChatMessage(new ChatComponentTranslation("GT5U.machines.nei_transfer.no_room"));
            case OTHER_FLUID_IN_TANK -> player
                .addChatMessage(new ChatComponentTranslation("GT5U.machines.nei_transfer.other_fluid"));
        }

        if (requestId == NO_REPLY) return;

        this.pending = null;
        RecipeTransferPlanner.Result result = transfer.result();
        if (result.outcome() != RecipeTransferPlanner.Outcome.TRANSFERRED) {
            reply(requestId, 0);
            return;
        }
        this.pending = request;
        this.pendingId = requestId;
        this.pendingCrafts = result.crafts();
        this.idleTicks = 0;
    }

    @Override
    public void detectAndSendChanges(boolean init) {
        if (this.pending == null) return;

        if (this.machine.mMaxProgresstime > 0) {
            this.idleTicks = 0;
            return;
        }

        // The machine looks for a recipe on its next tick after the transfer, which may come after this check
        if (++this.idleTicks < 2) return;

        // The machine may stop before the end, for lack of energy or output room: what is left was not processed
        int left = MachineRecipeTransfer.craftsInMachine(this.machine, this.pending);
        reply(this.pendingId, Math.max(0, this.pendingCrafts - left));
        this.pending = null;
    }

    private void reply(int requestId, int crafts) {
        syncToClient(PROCESSED, buffer -> {
            buffer.writeVarIntToBuffer(requestId);
            buffer.writeVarIntToBuffer(crafts);
        });
    }
}
