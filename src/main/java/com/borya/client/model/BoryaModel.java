package com.borya.client.model;

import com.borya.BoryaMod;
import com.borya.client.renderer.BoryaRenderState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;

public class BoryaModel extends HumanoidModel<BoryaRenderState> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(BoryaMod.MOD_ID, "borya"),
            "main"
    );

    private final ModelPart earLeft;
    private final ModelPart earRight;
    private final ModelPart leftPupil;
    private final ModelPart rightPupil;
    private final ModelPart leftEyelid;
    private final ModelPart rightEyelid;
    private final ModelPart tail;

    public BoryaModel(ModelPart root) {
        super(root);
        ModelPart head = root.getChild("head");
        ModelPart body = root.getChild("body");
        this.earLeft = head.getChild("ear_left");
        this.earRight = head.getChild("ear_right");
        this.leftPupil = head.getChild("left_pupil");
        this.rightPupil = head.getChild("right_pupil");
        this.leftEyelid = head.getChild("left_eyelid");
        this.rightEyelid = head.getChild("right_eyelid");
        this.tail = body.getChild("tail");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.getChild("head");
        PartDefinition body = root.getChild("body");

        head.addOrReplaceChild(
                "ear_left",
                CubeListBuilder.create().texOffs(20, 32).addBox(-1.5F, -3.0F, -1.0F, 3.0F, 3.0F, 2.0F),
                PartPose.offset(2.4F, -8.0F, 0.0F)
        );
        head.addOrReplaceChild(
                "ear_right",
                CubeListBuilder.create().texOffs(30, 32).addBox(-1.5F, -3.0F, -1.0F, 3.0F, 3.0F, 2.0F),
                PartPose.offset(-2.4F, -8.0F, 0.0F)
        );

        head.addOrReplaceChild(
                "left_eye_bg",
                CubeListBuilder.create().texOffs(0, 46).addBox(0.8F, -5.2F, -4.08F, 2.8F, 2.8F, 0.2F),
                PartPose.ZERO
        );
        head.addOrReplaceChild(
                "right_eye_bg",
                CubeListBuilder.create().texOffs(0, 46).addBox(-3.6F, -5.2F, -4.08F, 2.8F, 2.8F, 0.2F),
                PartPose.ZERO
        );

        head.addOrReplaceChild(
                "left_pupil",
                CubeListBuilder.create().texOffs(10, 46).addBox(-0.6F, -1.0F, 0.0F, 1.2F, 2.0F, 0.2F),
                PartPose.offset(2.2F, -3.8F, -4.22F)
        );
        head.addOrReplaceChild(
                "right_pupil",
                CubeListBuilder.create().texOffs(10, 46).addBox(-0.6F, -1.0F, 0.0F, 1.2F, 2.0F, 0.2F),
                PartPose.offset(-2.2F, -3.8F, -4.22F)
        );

        head.addOrReplaceChild(
                "left_eyelid",
                CubeListBuilder.create().texOffs(0, 52).addBox(0.8F, 0.0F, 0.0F, 2.8F, 1.8F, 0.2F),
                PartPose.offset(0.0F, -5.2F, -4.28F)
        );
        head.addOrReplaceChild(
                "right_eyelid",
                CubeListBuilder.create().texOffs(0, 52).addBox(-3.6F, 0.0F, 0.0F, 2.8F, 1.8F, 0.2F),
                PartPose.offset(0.0F, -5.2F, -4.28F)
        );

        body.addOrReplaceChild(
                "backpack",
                CubeListBuilder.create().texOffs(0, 32).addBox(-3.0F, 2.0F, 2.0F, 6.0F, 7.0F, 3.0F),
                PartPose.ZERO
        );
        body.addOrReplaceChild(
                "tail",
                CubeListBuilder.create().texOffs(20, 40).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 6.0F),
                PartPose.offset(0.0F, 10.5F, 2.0F)
        );

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(BoryaRenderState state) {
        super.setupAnim(state);

        float sway = (float) Math.sin(state.ageInTicks * 0.14F);
        this.tail.yRot = sway * (state.moodCode == 1 ? 0.50F : 0.22F);
        this.tail.xRot = state.moodCode == 2 ? -0.40F : 0.42F;

        float earTilt = state.moodCode == 2 ? 0.35F : (state.moodCode == 1 ? -0.10F + sway * 0.06F : 0.05F);
        this.earLeft.zRot = earTilt;
        this.earRight.zRot = -earTilt;

        this.leftPupil.x = 2.2F + state.eyeOffsetX;
        this.rightPupil.x = -2.2F + state.eyeOffsetX;
        this.leftPupil.y = -3.8F + state.eyeOffsetY;
        this.rightPupil.y = -3.8F + state.eyeOffsetY;

        boolean closed = state.sleepingOnBed || state.blinking;
        boolean grumpy = state.moodCode == 3 || state.moodCode == 4;
        this.leftEyelid.visible = closed || grumpy;
        this.rightEyelid.visible = closed || grumpy;
        this.leftPupil.visible = !closed;
        this.rightPupil.visible = !closed;
        if (closed) {
            this.leftEyelid.yScale = 1.65F;
            this.rightEyelid.yScale = 1.65F;
        } else if (grumpy) {
            this.leftEyelid.yScale = 0.72F;
            this.rightEyelid.yScale = 0.72F;
        }
    }
}
