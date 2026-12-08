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
    private final ModelPart leftEyeBg;
    private final ModelPart rightEyeBg;
    private final ModelPart leftPupil;
    private final ModelPart rightPupil;
    private final ModelPart leftTopLid;
    private final ModelPart rightTopLid;
    private final ModelPart leftBotLid;
    private final ModelPart rightBotLid;
    private final ModelPart tail;
    private final ModelPart tailTip;

    public BoryaModel(ModelPart root) {
        super(root);
        ModelPart head = root.getChild("head");
        ModelPart body = root.getChild("body");
        this.earLeft = head.getChild("ear_left");
        this.earRight = head.getChild("ear_right");
        this.leftEyeBg = head.getChild("left_eye_bg");
        this.rightEyeBg = head.getChild("right_eye_bg");
        this.leftPupil = head.getChild("left_pupil");
        this.rightPupil = head.getChild("right_pupil");
        this.leftTopLid = head.getChild("left_top_lid");
        this.rightTopLid = head.getChild("right_top_lid");
        this.leftBotLid = head.getChild("left_bot_lid");
        this.rightBotLid = head.getChild("right_bot_lid");
        this.tail = body.getChild("tail");
        this.tailTip = this.tail.getChild("tail_tip");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.getChild("head");
        PartDefinition body = root.getChild("body");

        head.addOrReplaceChild(
                "ear_left",
                CubeListBuilder.create().texOffs(0, 32).addBox(-1.5F, -3.0F, -1.0F, 3.0F, 3.0F, 2.0F),
                PartPose.offset(2.4F, -8.0F, 0.0F)
        );
        head.addOrReplaceChild(
                "ear_right",
                CubeListBuilder.create().texOffs(12, 32).addBox(-1.5F, -3.0F, -1.0F, 3.0F, 3.0F, 2.0F),
                PartPose.offset(-2.4F, -8.0F, 0.0F)
        );

        head.addOrReplaceChild(
                "left_eye_bg",
                CubeListBuilder.create().texOffs(0, 42).addBox(0.45F, -5.3F, -4.08F, 3.3F, 3.4F, 0.2F),
                PartPose.ZERO
        );
        head.addOrReplaceChild(
                "right_eye_bg",
                CubeListBuilder.create().texOffs(0, 42).addBox(-3.75F, -5.3F, -4.08F, 3.3F, 3.4F, 0.2F),
                PartPose.ZERO
        );

        head.addOrReplaceChild(
                "left_pupil",
                CubeListBuilder.create().texOffs(10, 42).addBox(-0.65F, -1.05F, 0.0F, 1.3F, 2.1F, 0.2F),
                PartPose.offset(2.1F, -3.6F, -4.18F)
        );
        head.addOrReplaceChild(
                "right_pupil",
                CubeListBuilder.create().texOffs(10, 42).addBox(-0.65F, -1.05F, 0.0F, 1.3F, 2.1F, 0.2F),
                PartPose.offset(-2.1F, -3.6F, -4.18F)
        );

        head.addOrReplaceChild(
                "left_top_lid",
                CubeListBuilder.create().texOffs(0, 48).addBox(-1.65F, 0.0F, 0.0F, 3.3F, 3.4F, 0.2F),
                PartPose.offset(2.1F, -5.3F, -4.24F)
        );
        head.addOrReplaceChild(
                "right_top_lid",
                CubeListBuilder.create().texOffs(0, 48).addBox(-1.65F, 0.0F, 0.0F, 3.3F, 3.4F, 0.2F),
                PartPose.offset(-2.1F, -5.3F, -4.24F)
        );

        head.addOrReplaceChild(
                "left_bot_lid",
                CubeListBuilder.create().texOffs(10, 48).addBox(-1.65F, -1.7F, 0.0F, 3.3F, 1.7F, 0.2F),
                PartPose.offset(2.1F, -1.9F, -4.24F)
        );
        head.addOrReplaceChild(
                "right_bot_lid",
                CubeListBuilder.create().texOffs(10, 48).addBox(-1.65F, -1.7F, 0.0F, 3.3F, 1.7F, 0.2F),
                PartPose.offset(-2.1F, -1.9F, -4.24F)
        );

        PartDefinition tailDef = body.addOrReplaceChild(
                "tail",
                CubeListBuilder.create().texOffs(24, 32).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 4.0F),
                PartPose.offset(0.0F, 10.5F, 2.0F)
        );
        tailDef.addOrReplaceChild(
                "tail_tip",
                CubeListBuilder.create().texOffs(38, 32).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 4.0F),
                PartPose.offset(0.0F, 0.0F, 3.8F)
        );

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(BoryaRenderState state) {
        this.head.y = 0.0F;
        this.body.y = 0.0F;
        this.rightArm.y = 2.0F;
        this.leftArm.y = 2.0F;
        this.rightLeg.y = 12.0F;
        this.leftLeg.y = 12.0F;
        this.rightArm.zRot = 0.0F;
        this.leftArm.zRot = 0.0F;
        this.head.zRot = 0.0F;

        super.setupAnim(state);

        if (state.sittingPose && !state.sleepingOnBed) {
            this.head.y = 6.0F;
            this.body.y = 6.0F;
            this.rightArm.y = 8.0F;
            this.leftArm.y = 8.0F;
            this.rightArm.xRot = -0.35F;
            this.leftArm.xRot = -0.35F;
            this.rightLeg.y = 18.0F;
            this.leftLeg.y = 18.0F;
            this.rightLeg.xRot = -1.28F;
            this.leftLeg.xRot = -1.28F;
            this.rightLeg.yRot = 0.24F;
            this.leftLeg.yRot = -0.24F;
        }

        if (state.happyJump && !state.sleepingOnBed) {
            float wave = (float) Math.sin(state.ageInTicks * 0.55F);
            this.rightArm.xRot = -2.2F + wave * 0.35F;
            this.leftArm.xRot = -2.2F - wave * 0.35F;
            this.rightArm.zRot = 0.28F;
            this.leftArm.zRot = -0.28F;
        } else if (state.curiousInspect && !state.sleepingOnBed) {
            this.head.zRot += state.headTilt;
            this.rightArm.xRot = -0.68F + (float) Math.sin(state.ageInTicks * 0.18F) * 0.10F;
            this.rightArm.zRot = -0.15F;
        } else {
            this.head.zRot += state.headTilt * 0.4F;
        }

        // Для скинов формата игрока (HumanPlayerMobs) скрываем кошачьи оверлеи, чтобы не было артефактов UV
        boolean isCustomPlayerSkin = state.skinId != null && state.skinId.startsWith("custom:");
        this.earLeft.visible = !isCustomPlayerSkin;
        this.earRight.visible = !isCustomPlayerSkin;
        this.leftEyeBg.visible = !isCustomPlayerSkin;
        this.rightEyeBg.visible = !isCustomPlayerSkin;
        this.tail.visible = !isCustomPlayerSkin;

        if (isCustomPlayerSkin) {
            this.leftPupil.visible = false;
            this.rightPupil.visible = false;
            this.leftTopLid.visible = false;
            this.rightTopLid.visible = false;
            this.leftBotLid.visible = false;
            this.rightBotLid.visible = false;
            this.tailTip.visible = false;
            return;
        }

        // Форма ушек и хвостика под встроенный вид животного
        String skin = state.skinId == null ? "borya" : state.skinId;
        this.earLeft.x = 2.4F;
        this.earRight.x = -2.4F;
        this.earLeft.y = -8.0F;
        this.earRight.y = -8.0F;
        this.earLeft.xScale = 1.0F;
        this.earRight.xScale = 1.0F;
        this.earLeft.yScale = 1.0F;
        this.earRight.yScale = 1.0F;
        this.tail.xScale = 1.0F;
        this.tail.yScale = 1.0F;
        this.tail.zScale = 1.0F;
        this.tailTip.visible = true;

        switch (skin) {
            case "rabbit" -> {
                this.earLeft.yScale = 2.05F;
                this.earRight.yScale = 2.05F;
                this.earLeft.xScale = 0.80F;
                this.earRight.xScale = 0.80F;
                this.tail.zScale = 0.50F;
                this.tailTip.visible = false;
            }
            case "panda", "sheep" -> {
                this.earLeft.x = 3.1F;
                this.earRight.x = -3.1F;
                this.earLeft.y = -7.2F;
                this.earRight.y = -7.2F;
                this.earLeft.yScale = 0.82F;
                this.earRight.yScale = 0.82F;
                this.tail.zScale = 0.50F;
                this.tailTip.visible = false;
            }
            case "cow" -> {
                this.earLeft.x = 2.8F;
                this.earRight.x = -2.8F;
                this.earLeft.xScale = 0.65F;
                this.earRight.xScale = 0.65F;
                this.earLeft.yScale = 1.15F;
                this.earRight.yScale = 1.15F;
            }
            case "fox", "wolf" -> {
                this.tail.xScale = 1.25F;
                this.tail.yScale = 1.25F;
            }
            default -> {
            }
        }

        // Хвост
        float wave1 = (float) Math.sin(state.ageInTicks * 0.15F);
        float wave2 = (float) Math.sin(state.ageInTicks * 0.15F - 0.9F);
        float amp = (state.moodCode == 1 || state.happyJump) ? 0.52F : (state.curiousInspect ? 0.32F : 0.20F);
        this.tail.yRot = wave1 * amp;
        this.tailTip.yRot = wave2 * amp * 1.2F;
        this.tail.xRot = state.moodCode == 2 ? -0.38F : (state.sittingPose ? 0.15F : 0.40F);
        this.tailTip.xRot = state.moodCode == 2 ? -0.25F : 0.22F;

        // Ушки
        float earRoll = switch (state.moodCode) {
            case 2 -> 0.55F;
            case 3 -> 0.32F;
            case 1 -> -0.12F + wave1 * 0.08F;
            case 5 -> -0.08F;
            default -> 0.05F;
        };
        this.earLeft.zRot = earRoll;
        this.earRight.zRot = -earRoll;

        // Зрачки
        float jitterX = state.moodCode == 2 ? (float) Math.sin(state.ageInTicks * 1.3F) * 0.18F : 0.0F;
        this.leftPupil.x = 2.1F + state.eyeLookX * 0.78F + jitterX;
        this.rightPupil.x = -2.1F + state.eyeLookX * 0.78F + jitterX;
        this.leftPupil.y = -3.6F + state.eyeLookY * 0.52F;
        this.rightPupil.y = -3.6F + state.eyeLookY * 0.52F;

        float pupilScaleX = state.moodCode == 2 ? 0.58F : (state.moodCode == 5 || state.moodCode == 1 ? 1.20F : 1.0F);
        float pupilScaleY = state.moodCode == 2 ? 0.62F : (state.moodCode == 5 ? 1.14F : 1.0F);
        this.leftPupil.xScale = pupilScaleX;
        this.rightPupil.xScale = pupilScaleX;
        this.leftPupil.yScale = pupilScaleY;
        this.rightPupil.yScale = pupilScaleY;

        // Веки
        float topRatio = state.sleepingOnBed ? 1.0F : state.blinkProgress;
        float botRatio = 0.0F;
        float browAngle = 0.0F;

        if (!state.sleepingOnBed) {
            switch (state.moodCode) {
                case 1 -> botRatio = Math.max(botRatio, 0.55F);
                case 2 -> {
                    topRatio = 0.0F;
                    botRatio = 0.0F;
                }
                case 3 -> {
                    topRatio = Math.max(topRatio, 0.38F);
                    browAngle = 0.20F;
                }
                case 4 -> topRatio = Math.max(topRatio, 0.54F);
                case 5 -> {
                    topRatio = Math.max(topRatio, 0.04F);
                    browAngle = -0.08F;
                }
                default -> {
                }
            }
        }

        this.leftTopLid.visible = topRatio > 0.02F;
        this.rightTopLid.visible = topRatio > 0.02F;
        this.leftTopLid.yScale = Math.min(1.02F, topRatio);
        this.rightTopLid.yScale = Math.min(1.02F, topRatio);
        this.leftTopLid.zRot = browAngle;
        this.rightTopLid.zRot = -browAngle;

        this.leftBotLid.visible = botRatio > 0.02F;
        this.rightBotLid.visible = botRatio > 0.02F;
        this.leftBotLid.yScale = Math.min(1.0F, botRatio);
        this.rightBotLid.yScale = Math.min(1.0F, botRatio);

        boolean eyesFullyClosed = state.sleepingOnBed || topRatio >= 0.92F;
        this.leftPupil.visible = !eyesFullyClosed;
        this.rightPupil.visible = !eyesFullyClosed;
    }
}
