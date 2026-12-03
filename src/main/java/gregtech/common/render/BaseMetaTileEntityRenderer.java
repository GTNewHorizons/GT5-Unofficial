package gregtech.common.render;

import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

import com.gtnewhorizons.angelica.api.tesr.culling.TesrCullPredicate;

import cpw.mods.fml.common.Optional;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.metatileentity.BaseMetaTileEntity;

@Optional.Interface(
    iface = "com.gtnewhorizons.angelica.api.tesr.culling.TesrCullPredicate",
    modid = "angelica|tesr_culling")
public class BaseMetaTileEntityRenderer extends TileEntitySpecialRenderer implements TesrCullPredicate {

    @Override
    @Optional.Method(modid = "angelica|tesr_culling")
    public boolean angelica$canSkipRender(TileEntity tileEntity) {
        if (!(tileEntity instanceof BaseMetaTileEntity baseTileEntity)) return false;
        IMetaTileEntity metaTileEntity = baseTileEntity.getMetaTileEntity();
        return metaTileEntity != null && !(metaTileEntity instanceof IMTERenderer);
    }

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float timeSinceLastTick) {
        if (!(te instanceof BaseMetaTileEntity baseTE)) return;
        if (baseTE.getMetaTileEntity() instanceof IMTERenderer renderer) {
            renderer.renderTESR(x, y, z, timeSinceLastTick);
        }
    }
}
