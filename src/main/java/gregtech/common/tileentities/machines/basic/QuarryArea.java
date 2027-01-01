package gregtech.common.tileentities.machines.basic;

import net.minecraftforge.common.util.ForgeDirection;

/** Describes a pit next to the controller. Length runs along {@code direction}, width runs across. */
public record QuarryArea(int width, int length, int depth, ForgeDirection direction) {

    public static final int MAX_SIDE = 256;
    public static final int MAX_DEPTH = 256;
    public static final int HEIGHT = 3;

    public QuarryArea {
        width = Math.max(1, Math.min(MAX_SIDE, width));
        length = Math.max(1, Math.min(MAX_SIDE, length));
        depth = Math.max(1, Math.min(MAX_DEPTH, depth));
        if (direction.offsetX == 0 && direction.offsetZ == 0) direction = ForgeDirection.SOUTH;
    }

    public int frameLength() {
        return 4 * HEIGHT + 2 * (width + length);
    }

    public int volume(int controllerY) {
        return width * length * (Math.min(depth, controllerY) + Math.min(HEIGHT, 255 - controllerY) + 1);
    }

    // Odd layers run the path backwards, so the head descends in place
    private int indexInLayer(int cursor) {
        int size = width * length;
        int offset = cursor % (2 * size);
        return offset < size ? offset : 2 * size - offset - 1;
    }

    public int across(int cursor) {
        int index = indexInLayer(cursor);
        return ((index / width) % 2 == 0 ? index % width : width - 1 - index % width) - width / 2;
    }

    public int forward(int cursor) {
        return 1 + indexInLayer(cursor) / width;
    }

    public int x(int cursor) {
        return direction.offsetX * forward(cursor) + direction.offsetZ * across(cursor);
    }

    public int y(int cursor, int controllerY) {
        return Math.min(255, controllerY + HEIGHT) - cursor / (width * length);
    }

    public int z(int cursor) {
        return direction.offsetZ * forward(cursor) - direction.offsetX * across(cursor);
    }
}
