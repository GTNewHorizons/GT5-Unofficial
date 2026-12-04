package kekztech.client.render;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.opengl.GL11;

import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.client.registry.RenderingRegistry;
import kekztech.common.blocks.BlockLapotronicEnergyUnit;

public class RenderLapotronicEnergyUnit implements ISimpleBlockRenderingHandler {

    private static final int[][] UV_ROTATIONS = createUVRotations();

    private final int renderId = RenderingRegistry.getNextAvailableRenderId();

    public RenderLapotronicEnergyUnit() {
        BlockLapotronicEnergyUnit.setRenderId(renderId);
    }

    @Override
    public int getRenderId() {
        return renderId;
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return true;
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks renderer) {
        ExtendedFacing facing = BlockLapotronicEnergyUnit.getFacing(world, x, y, z);
        renderer.setRenderBoundsFromBlock(block);

        if (facing == null || renderer.hasOverrideBlockTexture()) {
            return renderer.renderStandardBlock(block, x, y, z);
        }

        int[] rotations = UV_ROTATIONS[facing.getIndex()];

        int bottom = renderer.uvRotateBottom;
        int top = renderer.uvRotateTop;
        int east = renderer.uvRotateEast;
        int west = renderer.uvRotateWest;
        int north = renderer.uvRotateNorth;
        int south = renderer.uvRotateSouth;

        try {
            renderer.uvRotateBottom = rotations[ForgeDirection.DOWN.ordinal()];
            renderer.uvRotateTop = rotations[ForgeDirection.UP.ordinal()];
            renderer.uvRotateEast = rotations[ForgeDirection.NORTH.ordinal()];
            renderer.uvRotateWest = rotations[ForgeDirection.SOUTH.ordinal()];
            renderer.uvRotateNorth = rotations[ForgeDirection.WEST.ordinal()];
            renderer.uvRotateSouth = rotations[ForgeDirection.EAST.ordinal()];

            return renderer.renderStandardBlock(block, x, y, z);
        } finally {
            renderer.uvRotateBottom = bottom;
            renderer.uvRotateTop = top;
            renderer.uvRotateEast = east;
            renderer.uvRotateWest = west;
            renderer.uvRotateNorth = north;
            renderer.uvRotateSouth = south;
        }
    }

    private static int[][] createUVRotations() {
        ExtendedFacing[] facings = ExtendedFacing.values();
        int[][] rotations = new int[facings.length][ForgeDirection.VALID_DIRECTIONS.length];

        for (ExtendedFacing facing : facings) {
            ForgeDirection up = facing.getRelativeUpInWorld();
            ForgeDirection forward = facing.getRelativeForwardInWorld();

            for (ForgeDirection face : ForgeDirection.VALID_DIRECTIONS) {
                rotations[facing.getIndex()][face.ordinal()] = rotation(face, textureUp(face, up, forward));
            }
        }

        return rotations;
    }

    private static ForgeDirection textureUp(ForgeDirection face, ForgeDirection up, ForgeDirection forward) {
        return face == up || face == up.getOpposite() ? forward : up;
    }

    private static int rotation(ForgeDirection face, ForgeDirection up) {
        return switch (face) {
            case DOWN -> up == ForgeDirection.NORTH ? 0
                : up == ForgeDirection.SOUTH ? 3 : up == ForgeDirection.EAST ? 2 : 1;
            case UP -> up == ForgeDirection.NORTH ? 0
                : up == ForgeDirection.SOUTH ? 3 : up == ForgeDirection.EAST ? 1 : 2;
            case NORTH -> up == ForgeDirection.UP ? 0
                : up == ForgeDirection.DOWN ? 3 : up == ForgeDirection.EAST ? 2 : 1;
            case SOUTH -> up == ForgeDirection.UP ? 0
                : up == ForgeDirection.DOWN ? 3 : up == ForgeDirection.EAST ? 1 : 2;
            case WEST -> up == ForgeDirection.UP ? 0
                : up == ForgeDirection.DOWN ? 3 : up == ForgeDirection.SOUTH ? 1 : 2;
            case EAST -> up == ForgeDirection.UP ? 0
                : up == ForgeDirection.DOWN ? 3 : up == ForgeDirection.SOUTH ? 2 : 1;
            default -> 0;
        };
    }

    @Override
    public void renderInventoryBlock(Block block, int metadata, int modelId, RenderBlocks renderer) {
        renderer.setRenderBoundsFromBlock(block);
        Tessellator tessellator = Tessellator.instance;

        GL11.glPushMatrix();

        try {
            GL11.glTranslatef(-0.5f, -0.5f, -0.5f);

            for (ForgeDirection face : ForgeDirection.VALID_DIRECTIONS) {
                tessellator.startDrawingQuads();
                tessellator.setNormal(face.offsetX, face.offsetY, face.offsetZ);

                var icon = block.getIcon(face.ordinal(), metadata);

                switch (face) {
                    case DOWN -> renderer.renderFaceYNeg(block, 0, 0, 0, icon);
                    case UP -> renderer.renderFaceYPos(block, 0, 0, 0, icon);
                    case NORTH -> renderer.renderFaceZNeg(block, 0, 0, 0, icon);
                    case SOUTH -> renderer.renderFaceZPos(block, 0, 0, 0, icon);
                    case WEST -> renderer.renderFaceXNeg(block, 0, 0, 0, icon);
                    case EAST -> renderer.renderFaceXPos(block, 0, 0, 0, icon);
                    default -> {}
                }

                tessellator.draw();
            }
        } finally {
            GL11.glPopMatrix();
        }
    }
}
