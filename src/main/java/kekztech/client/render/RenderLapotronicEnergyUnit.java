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

        ForgeDirection up = facing.getRelativeUpInWorld();
        ForgeDirection forward = facing.getRelativeForwardInWorld();
        int bottom = renderer.uvRotateBottom;
        int top = renderer.uvRotateTop;
        int east = renderer.uvRotateEast;
        int west = renderer.uvRotateWest;
        int north = renderer.uvRotateNorth;
        int south = renderer.uvRotateSouth;

        try {
            // RenderBlocks names its lateral UV fields differently from ForgeDirection.
            renderer.uvRotateBottom = rotation(ForgeDirection.DOWN, textureUp(ForgeDirection.DOWN, up, forward));
            renderer.uvRotateTop = rotation(ForgeDirection.UP, textureUp(ForgeDirection.UP, up, forward));
            renderer.uvRotateEast = rotation(ForgeDirection.NORTH, textureUp(ForgeDirection.NORTH, up, forward));
            renderer.uvRotateWest = rotation(ForgeDirection.SOUTH, textureUp(ForgeDirection.SOUTH, up, forward));
            renderer.uvRotateNorth = rotation(ForgeDirection.WEST, textureUp(ForgeDirection.WEST, up, forward));
            renderer.uvRotateSouth = rotation(ForgeDirection.EAST, textureUp(ForgeDirection.EAST, up, forward));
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

    private static ForgeDirection textureUp(ForgeDirection face, ForgeDirection up, ForgeDirection forward) {
        // End caps point toward the controller's front; side textures follow the structure's height.
        return face == up || face == up.getOpposite() ? forward : up;
    }

    private static int rotation(ForgeDirection face, ForgeDirection up) {
        // Vanilla rotation 3 is a half turn. The quarter-turn numbering depends on the face.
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
