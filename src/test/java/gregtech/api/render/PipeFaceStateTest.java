package gregtech.api.render;

import static net.minecraftforge.common.util.ForgeDirection.DOWN;
import static net.minecraftforge.common.util.ForgeDirection.EAST;
import static net.minecraftforge.common.util.ForgeDirection.NORTH;
import static net.minecraftforge.common.util.ForgeDirection.SOUTH;
import static net.minecraftforge.common.util.ForgeDirection.UP;
import static net.minecraftforge.common.util.ForgeDirection.WEST;
import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraftforge.common.util.ForgeDirection;

import org.junit.jupiter.api.Test;

class PipeFaceStateTest {

    @Test
    void topFaceNumbersEveryInPlaneMaskInTextureOrder() {
        assertEquals(0, PipeFaceState.of(UP, 0));
        assertEquals(1, top(NORTH));
        assertEquals(2, top(EAST));
        assertEquals(3, top(SOUTH));
        assertEquals(4, top(WEST));
        assertEquals(5, top(NORTH, EAST));
        assertEquals(6, top(EAST, SOUTH));
        assertEquals(7, top(SOUTH, WEST));
        assertEquals(8, top(WEST, NORTH));
        assertEquals(9, top(WEST, EAST));
        assertEquals(10, top(NORTH, SOUTH));
        assertEquals(11, top(WEST, EAST, NORTH));
        assertEquals(12, top(NORTH, SOUTH, EAST));
        assertEquals(13, top(WEST, EAST, SOUTH));
        assertEquals(14, top(NORTH, SOUTH, WEST));
        assertEquals(15, top(NORTH, EAST, SOUTH, WEST));
    }

    @Test
    void eachFaceReadsItsOwnUpAndRight() {
        assertFace(UP, NORTH, EAST);
        assertFace(DOWN, NORTH, WEST);
        assertFace(NORTH, UP, WEST);
        assertFace(SOUTH, UP, EAST);
        assertFace(WEST, UP, SOUTH);
        assertFace(EAST, UP, NORTH);
    }

    @Test
    void connectionsOutOfTheFacePlaneAreIgnored() {
        assertEquals(1, PipeFaceState.of(UP, mask(UP, DOWN, NORTH)));
        assertEquals(0, PipeFaceState.of(NORTH, mask(NORTH, SOUTH)));
    }

    private static void assertFace(ForgeDirection face, ForgeDirection up, ForgeDirection right) {
        assertEquals(1, PipeFaceState.of(face, mask(up)), face + " up");
        assertEquals(2, PipeFaceState.of(face, mask(right)), face + " right");
        assertEquals(3, PipeFaceState.of(face, mask(up.getOpposite())), face + " down");
        assertEquals(4, PipeFaceState.of(face, mask(right.getOpposite())), face + " left");
    }

    private static int top(ForgeDirection... connected) {
        return PipeFaceState.of(UP, mask(connected));
    }

    private static int mask(ForgeDirection... connected) {
        int mask = 0;
        for (ForgeDirection direction : connected) mask |= direction.flag;
        return mask;
    }
}
