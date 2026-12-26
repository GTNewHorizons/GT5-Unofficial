package gregtech.api.render;

import static net.minecraftforge.common.util.ForgeDirection.EAST;
import static net.minecraftforge.common.util.ForgeDirection.NORTH;
import static net.minecraftforge.common.util.ForgeDirection.SOUTH;
import static net.minecraftforge.common.util.ForgeDirection.UP;
import static net.minecraftforge.common.util.ForgeDirection.WEST;

import net.minecraftforge.common.util.ForgeDirection;

/// Picks which of the 16 connection-state textures an unconnected pipe or wire face draws.
///
/// A face's state comes from the four connections in its plane, as its texture shows them. Side faces show world up
/// as image up and are read from outside the block. The top and bottom faces show north as image up, the top read
/// from above and the bottom from below.
///
/// The states, in texture order: 0 unconnected; 1 to 4 a single connection up, right, down, and left; 5 to 8 the
/// corners up-right, right-down, down-left, and left-up; 9 horizontal and 10 vertical; 11 to 14 the T-junctions
/// horizontal with up, vertical with right, horizontal with down, and vertical with left; 15 all four.
public final class PipeFaceState {

    public static final int COUNT = 16;

    /// Image up and image right of each face, indexed by [ForgeDirection#ordinal].
    private static final ForgeDirection[][] FACE_AXES = { { NORTH, WEST }, { NORTH, EAST }, { UP, WEST }, { UP, EAST },
        { UP, SOUTH }, { UP, NORTH } };

    /// The state of each in-plane mask with bits up 1, right 2, down 4, and left 8.
    private static final int[] STATE_BY_MASK = { 0, 1, 2, 5, 3, 10, 6, 12, 4, 8, 9, 11, 7, 14, 13, 15 };

    private PipeFaceState() {}

    /// Returns the state of `face` for a pipe with the [gregtech.api.interfaces.metatileentity.IConnectable]
    /// connection mask `connections`.
    public static int of(ForgeDirection face, int connections) {
        ForgeDirection up = FACE_AXES[face.ordinal()][0];
        ForgeDirection right = FACE_AXES[face.ordinal()][1];
        int mask = bit(connections, up, 1) | bit(connections, right, 2)
            | bit(connections, up.getOpposite(), 4)
            | bit(connections, right.getOpposite(), 8);
        return STATE_BY_MASK[mask];
    }

    private static int bit(int connections, ForgeDirection direction, int bit) {
        return (connections & direction.flag) != 0 ? bit : 0;
    }
}
