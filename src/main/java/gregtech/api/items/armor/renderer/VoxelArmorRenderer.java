package gregtech.api.items.armor.renderer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

public class VoxelArmorRenderer extends ModelBiped {

    /** Animations with this name loop for as long as the armor is worn. */
    public static final String IDLE_ANIMATION = "idle";

    private static final float PIXEL_SCALE = 0.0625F;
    private static final float RAD_TO_DEG = 180F / (float) Math.PI;
    private static final float TICKS_PER_SECOND = 20.0F;

    private final BakedArmorModel bakedModel;
    private final ResourceLocation compiledTexture;
    private final Map<BakedBone, Integer> displayLists = new IdentityHashMap<>();
    private boolean isCompiled = false;

    private final List<AnimationClip> idleAnimations = new ArrayList<>();
    private final Map<String, BoneTransform> poseByBoneName = new HashMap<>();

    public VoxelArmorRenderer(float scale, BakedArmorModel bakedModel, ResourceLocation compiledTexture) {
        super(scale, 0, 64, 64);
        this.bakedModel = bakedModel;
        this.compiledTexture = compiledTexture;

        for (AnimationClip animation : bakedModel.animations) {
            if (IDLE_ANIMATION.equals(animation.name)) idleAnimations.add(animation);
        }
        for (BakedBone bodyPart : bakedModel.bonesByName.values()) {
            registerAnimatedBones(bodyPart);
        }
    }

    private void registerAnimatedBones(BakedBone bone) {
        for (BakedBone child : bone.children) {
            poseByBoneName.put(child.name, new BoneTransform());
            registerAnimatedBones(child);
        }
    }

    public ResourceLocation getCompiledTexture() {
        return compiledTexture;
    }

    private void compileModelToOpenGL() {
        for (BakedBone bodyPart : bakedModel.bonesByName.values()) {
            compileBoneTree(bodyPart);
        }
        isCompiled = true;
    }

    private void compileBoneTree(BakedBone bone) {
        displayLists.put(bone, compileBone(bone));
        for (BakedBone child : bone.children) {
            compileBoneTree(child);
        }
    }

    private int compileBone(BakedBone bone) {
        float inverseTextureWidth = 1.0F / bakedModel.textureWidth;
        float inverseTextureHeight = 1.0F / bakedModel.textureHeight;

        int displayListId = GLAllocation.generateDisplayLists(1);
        GL11.glNewList(displayListId, GL11.GL_COMPILE);

        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        for (BakedPolygon polygon : bone.polygons) {
            tessellator.setNormal(polygon.normalX, polygon.normalY, polygon.normalZ);
            for (int quadCorner = 0; quadCorner < 4; quadCorner++) {
                int sourceVertex = Math.min(quadCorner, polygon.vertexCount - 1);
                tessellator.addVertexWithUV(
                    polygon.positions[sourceVertex * 3] - bone.pivotX,
                    polygon.positions[sourceVertex * 3 + 1] - bone.pivotY,
                    polygon.positions[sourceVertex * 3 + 2] - bone.pivotZ,
                    polygon.textureUVs[sourceVertex * 2] * inverseTextureWidth,
                    polygon.textureUVs[sourceVertex * 2 + 1] * inverseTextureHeight);
            }
        }
        tessellator.draw();

        GL11.glEndList();
        return displayListId;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        if (!isCompiled) compileModelToOpenGL();

        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        updatePose(ageInTicks / TICKS_PER_SECOND);

        if (compiledTexture != null) {
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(compiledTexture);
        }

        GL11.glEnable(GL11.GL_NORMALIZE);
        if (bipedHead.showModel) renderBodyPart("head", bipedHead);
        if (bipedBody.showModel) renderBodyPart("body", bipedBody);
        if (bipedRightArm.showModel) renderBodyPart("right_arm", bipedRightArm);
        if (bipedLeftArm.showModel) renderBodyPart("left_arm", bipedLeftArm);
        if (bipedRightLeg.showModel) renderBodyPart("right_leg", bipedRightLeg);
        if (bipedLeftLeg.showModel) renderBodyPart("left_leg", bipedLeftLeg);
        GL11.glDisable(GL11.GL_NORMALIZE);
    }

    private void updatePose(float timeSeconds) {
        if (poseByBoneName.isEmpty()) return;

        for (BoneTransform transform : poseByBoneName.values()) {
            transform.reset();
        }
        for (AnimationClip animation : idleAnimations) {
            animation.applyTo(timeSeconds, poseByBoneName);
        }
    }

    private void renderBodyPart(String boneName, ModelRenderer vanillaPart) {
        BakedBone bone = bakedModel.bonesByName.get(boneName);
        if (bone == null || vanillaPart.isHidden) return;

        GL11.glPushMatrix();
        GL11.glTranslatef(
            vanillaPart.rotationPointX * PIXEL_SCALE,
            vanillaPart.rotationPointY * PIXEL_SCALE,
            vanillaPart.rotationPointZ * PIXEL_SCALE);

        if (vanillaPart.rotateAngleZ != 0.0F) GL11.glRotatef(vanillaPart.rotateAngleZ * RAD_TO_DEG, 0.0F, 0.0F, 1.0F);
        if (vanillaPart.rotateAngleY != 0.0F) GL11.glRotatef(vanillaPart.rotateAngleY * RAD_TO_DEG, 0.0F, 1.0F, 0.0F);
        if (vanillaPart.rotateAngleX != 0.0F) GL11.glRotatef(vanillaPart.rotateAngleX * RAD_TO_DEG, 1.0F, 0.0F, 0.0F);

        GL11.glCallList(displayLists.get(bone));
        for (BakedBone child : bone.children) {
            renderAnimatedBone(child, bone);
        }

        GL11.glPopMatrix();
    }

    private void renderAnimatedBone(BakedBone bone, BakedBone parent) {
        GL11.glPushMatrix();
        GL11.glTranslatef(bone.pivotX - parent.pivotX, bone.pivotY - parent.pivotY, bone.pivotZ - parent.pivotZ);

        BoneTransform transform = poseByBoneName.get(bone.name);
        if (transform != null) {
            GL11.glTranslatef(transform.positionX, transform.positionY, transform.positionZ);
            if (transform.rotationZ != 0.0F) GL11.glRotatef(transform.rotationZ, 0.0F, 0.0F, 1.0F);
            if (transform.rotationY != 0.0F) GL11.glRotatef(transform.rotationY, 0.0F, 1.0F, 0.0F);
            if (transform.rotationX != 0.0F) GL11.glRotatef(transform.rotationX, 1.0F, 0.0F, 0.0F);
            GL11.glScalef(transform.scaleX, transform.scaleY, transform.scaleZ);
        }

        GL11.glCallList(displayLists.get(bone));
        for (BakedBone child : bone.children) {
            renderAnimatedBone(child, bone);
        }

        GL11.glPopMatrix();
    }

    public void deleteOpenGLData() {
        if (!isCompiled) return;

        for (Integer listId : displayLists.values()) {
            GLAllocation.deleteDisplayLists(listId);
        }
        displayLists.clear();
        isCompiled = false;
    }
}
