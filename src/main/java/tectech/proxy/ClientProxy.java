package tectech.proxy;

import static tectech.TecTech.RANDOM;
import static tectech.thing.casing.TTCasingsContainer.eyeOfHarmonyRenderBlock;
import static tectech.thing.casing.TTCasingsContainer.forgeOfGodsRenderBlock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.item.Item;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.World;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.entity.fx.WeightlessParticleFX;

import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.client.registry.RenderingRegistry;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.common.render.RenderInit;
import tectech.Reference;
import tectech.client.USSStarFX;
import tectech.rendering.EOH.EOHRenderingUtils;
import tectech.rendering.EOH.EOHTileEntitySR;
import tectech.rendering.EOH.ItemRenderEOH;
import tectech.rendering.EOH.USSStarRenderer;
import tectech.thing.block.BlockGodforgeGlass;
import tectech.thing.block.BlockQuantumGlass;
import tectech.thing.block.RenderDoubleSidedGlass;
import tectech.thing.block.RenderForgeOfGods;
import tectech.thing.block.TileEntityEyeOfHarmony;
import tectech.thing.block.TileEntityForgeOfGods;
import tectech.thing.item.ItemRenderForgeOfGods;
import tectech.voidcraft.item.ItemVoidbaseBlueprint;
import tectech.voidcraft.item.ItemVoidcraft;
import tectech.voidcraft.render.RenderVoidcraftAssembler;
import tectech.voidcraft.render.RenderVoidcraftBlueprintItem;
import tectech.voidcraft.render.RenderVoidcraftShip;
import tectech.voidcraft.render.TileEntityVoidcraftShip;
import tectech.voidcraft.render.VoidcraftShaders;

public class ClientProxy extends CommonProxy {

    @Override
    public void registerRenderInfo() {
        RenderingRegistry.registerBlockHandler(
            new RenderDoubleSidedGlass(() -> BlockQuantumGlass.stuff, BlockQuantumGlass.renderID));

        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(eyeOfHarmonyRenderBlock), new ItemRenderEOH());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityEyeOfHarmony.class, new EOHTileEntitySR());

        // Voidcraft (EoH rework, Phase 3) — the ship hologram: the actual digitized ship rendered as a 3D model
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityVoidcraftShip.class, new RenderVoidcraftShip());
        // The fleet's mining/construction lasers draw in the world-last pass (after the EoH space shell has
        // written its depth): the tile-entity pass fills the queue, this handler drains it once per frame.
        MinecraftForge.EVENT_BUS.register(new RenderVoidcraftShip.BeamWorldLastRenderer());
        // The assemblers' scan wireframe, scanning planes and preview hologram draw in the same world-last
        // pass (same ordering guarantees as the fleet beams).
        MinecraftForge.EVENT_BUS.register(new RenderVoidcraftAssembler());
        // The Dimensional Gateways' openings (a window into the system) draw in the same world-last pass.
        MinecraftForge.EVENT_BUS.register(new tectech.voidcraft.render.RenderGatewayPortal());
        // The supernova/hypernova show's client sparks emit from the client tick — the EoH tile renderer only
        // reports which stars are mid-show.
        MinecraftForge.EVENT_BUS.register(new USSStarFX());

        // The blueprint items (ship + base) render the actual 3D model of the craft they carry, in inventory,
        // in hand and when dropped, instead of a single flat texture.
        MinecraftForgeClient.registerItemRenderer(ItemVoidcraft.INSTANCE, new RenderVoidcraftBlueprintItem(false));
        MinecraftForgeClient
            .registerItemRenderer(ItemVoidbaseBlueprint.INSTANCE, new RenderVoidcraftBlueprintItem(true));

        RenderingRegistry.registerBlockHandler(
            new RenderDoubleSidedGlass(() -> BlockGodforgeGlass.Icon, BlockGodforgeGlass.renderID));

        MinecraftForgeClient
            .registerItemRenderer(Item.getItemFromBlock(forgeOfGodsRenderBlock), new ItemRenderForgeOfGods());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityForgeOfGods.class, new RenderForgeOfGods());

        RenderInit.onAtlasStitched(RenderForgeOfGods::reload);
        RenderInit.onResourceReload(EOHRenderingUtils::reloadShaders);
        // The shaded USS star family (surface / corona / shock front) — falls back to the legacy look when absent.
        RenderInit.onResourceReload(USSStarRenderer::reload);
        // The voidcraft shader family (color / beam / ripple) rebakes on resource reload — the model cache and
        // every baked VAO go with it (VoidcraftShaders.reload cascades the release).
        RenderInit.onResourceReload(VoidcraftShaders::reload);
    }

    @Override
    public void em_particle(IGregTechTileEntity aMuffler, ForgeDirection facing) { // CUTE!
        float xPos = facing.offsetX * 0.76F + aMuffler.getXCoord() + 0.25F;
        float yPos = facing.offsetY * 0.76F + aMuffler.getYCoord() + 0.25F;
        float zPos = facing.offsetZ * 0.76F + aMuffler.getZCoord() + 0.25F;

        EntityFX particle = new WeightlessParticleFX(
            aMuffler.getWorld(),
            xPos + RANDOM.nextFloat() * 0.5F,
            yPos + RANDOM.nextFloat() * 0.5F,
            zPos + RANDOM.nextFloat() * 0.5F,
            0,
            0,
            0);
        particle.setRBGColorF(0, 0.6F * RANDOM.nextFloat(), 0.8f);
        Minecraft.getMinecraft().effectRenderer.addEffect(particle);
    }

    @Override
    public void pollutor_particle(IGregTechTileEntity aMuffler, ForgeDirection facing) {
        float xPos = facing.offsetX * 0.76F + aMuffler.getXCoord() + 0.25F;
        float yPos = facing.offsetY * 0.76F + aMuffler.getYCoord() + 0.25F;
        float zPos = facing.offsetZ * 0.76F + aMuffler.getZCoord() + 0.25F;

        float ySpd = facing.offsetY * 0.1F + 0.2F + 0.1F * (float) RANDOM.nextGaussian();
        float xSpd;
        float zSpd;

        if (facing.offsetY == -1) {
            float temp = RANDOM.nextFloat() * 2 * (float) Math.PI;
            xSpd = (float) Math.sin(temp) * 0.1F * (float) RANDOM.nextGaussian();
            zSpd = (float) Math.cos(temp) * 0.1F * (float) RANDOM.nextGaussian();
        } else {
            xSpd = facing.offsetX * (0.1F + 0.2F * (float) RANDOM.nextGaussian());
            zSpd = facing.offsetZ * (0.1F + 0.2F * (float) RANDOM.nextGaussian());
        }
        aMuffler.getWorld()
            .spawnParticle(
                "largesmoke",
                xPos + RANDOM.nextFloat() * 0.5F,
                yPos + RANDOM.nextFloat() * 0.5F,
                zPos + RANDOM.nextFloat() * 0.5F,
                xSpd,
                ySpd,
                zSpd);
        aMuffler.getWorld()
            .spawnParticle(
                "largesmoke",
                xPos + RANDOM.nextFloat() * 0.5F,
                yPos + RANDOM.nextFloat() * 0.5F,
                zPos + RANDOM.nextFloat() * 0.5F,
                xSpd,
                ySpd,
                zSpd);
        aMuffler.getWorld()
            .spawnParticle(
                "largesmoke",
                xPos + RANDOM.nextFloat() * 0.5F,
                yPos + RANDOM.nextFloat() * 0.5F,
                zPos + RANDOM.nextFloat() * 0.5F,
                xSpd,
                ySpd,
                zSpd);
    }

    @Override
    public void em_particle(World w, double x, double y, double z) { // CUTE!
        EntityFX particle = new WeightlessParticleFX(
            w,
            x + RANDOM.nextFloat() * 0.5F,
            y + RANDOM.nextFloat() * 0.5F,
            z + RANDOM.nextFloat() * 0.5F,
            0,
            0,
            0);
        particle.setRBGColorF(0, 0.6F * RANDOM.nextFloat(), 0.8f);
        Minecraft.getMinecraft().effectRenderer.addEffect(particle);
    }

    @Override
    public void pollutor_particle(World w, double x, double y, double z) {
        w.spawnParticle(
            "largesmoke",
            x + RANDOM.nextFloat() * 0.5F,
            y + RANDOM.nextFloat() * 0.5F,
            z + RANDOM.nextFloat() * 0.5F,
            0,
            0,
            0);
    }

    @Override
    public World getClientWorld() {
        return FMLClientHandler.instance()
            .getClient().theWorld;
    }

    @Override
    public void printInchat(String... strings) {
        GuiNewChat chat = Minecraft.getMinecraft().ingameGUI.getChatGUI();
        for (String s : strings) {
            chat.printChatMessage(new ChatComponentText(s));
        }
    }

    @Override
    public void playSound(IGregTechTileEntity base, String name) {
        base.getWorld()
            .playSoundEffect(base.getXCoord(), base.getYCoord(), base.getZCoord(), Reference.MODID + ':' + name, 1, 1);
    }

    @Override
    public void renderAABB(World w, AxisAlignedBB box) {
        em_particle(w, box.minX, box.minY, box.minZ);
        em_particle(w, box.minX, box.minY, box.maxZ);
        em_particle(w, box.minX, box.maxY, box.maxZ);
        em_particle(w, box.minX, box.maxY, box.minZ);
        em_particle(w, box.maxX, box.maxY, box.minZ);
        em_particle(w, box.maxX, box.maxY, box.maxZ);
        em_particle(w, box.maxX, box.minY, box.maxZ);
        em_particle(w, box.maxX, box.minY, box.minZ);
    }

}
