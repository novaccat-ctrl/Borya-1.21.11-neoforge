package com.borya.client.renderer;

import com.borya.client.BoryaSkinManager;
import com.borya.client.model.BoryaModel;
import com.borya.entity.BoryaEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.Identifier;

public class BoryaRenderer extends HumanoidMobRenderer<BoryaEntity, BoryaRenderState, BoryaModel> {

    public BoryaRenderer(EntityRendererProvider.Context context) {
        super(context, new BoryaModel(context.bakeLayer(BoryaModel.LAYER_LOCATION)), 0.45F);
    }

    @Override
    public BoryaRenderState createRenderState() {
        return new BoryaRenderState();
    }

    @Override
    public void extractRenderState(BoryaEntity entity, BoryaRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.moodCode = entity.getMoodCode();
        state.sleepingOnBed = entity.isSleepingOnBed() || entity.isUnconscious();
        state.curiousInspect = entity.isCuriousCrouching();
        state.sittingPose = entity.isSittingPose();
        state.happyJump = entity.isHappyJumping();
        state.isCrouching = entity.isCuriousCrouching() || entity.isCrouching();
        state.headTilt = entity.getHeadTilt();
        state.eyeLookX = entity.getEyeLookX();
        state.eyeLookY = entity.getEyeLookY();
        state.skinId = entity.getSkinId();
        state.dyeColor = entity.getDyeColor();
        state.dyeSpinTicks = entity.getDyeSpinTicks();

        if (state.sleepingOnBed) {
            state.blinkProgress = 1.0F;
        } else {
            int cycle = entity.tickCount % 88;
            if (cycle == 0 || cycle == 5) {
                state.blinkProgress = 0.45F;
            } else if (cycle >= 1 && cycle <= 4) {
                state.blinkProgress = 1.0F;
            } else {
                state.blinkProgress = 0.0F;
            }
        }
    }

    @Override
    protected void setupRotations(BoryaRenderState state, PoseStack poseStack, float bodyRot, float scale) {
        super.setupRotations(state, poseStack, bodyRot, scale);
        if (state.dyeSpinTicks > 0) {
            poseStack.mulPose(Axis.YP.rotationDegrees(state.dyeSpinTicks * 30.0F));
        }
        if (state.sleepingOnBed) {
            poseStack.translate(0.0F, 0.28F, -0.35F);
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        }
    }

    @Override
    public Identifier getTextureLocation(BoryaRenderState renderState) {
        return BoryaSkinManager.resolveTexture(renderState.skinId, renderState.dyeColor);
    }
}
