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

    // 2-й слой стандартного скина игрока (куртка, рукава, штанины) + ушки/хвост для человечков
    private final ModelPart jacket;
    private final ModelPart rightSleeve;
    private final ModelPart leftSleeve;
    private final ModelPart rightPants;
    private final ModelPart leftPants;
    private final ModelPart animalEarLeft;
    private final ModelPart animalEarRight;
    private final ModelPart animalTail;
    private final ModelPart animalTailTip;

    public BoryaModel(ModelPart root) {
        super(root);
        ModelPart head = root.getChild("head");
        ModelPart body = root.getChild("body");
        ModelPart rArm = root.getChild("right_arm");
        ModelPart lArm = root.getChild("left_arm");
        ModelPart rLeg = root.getChild("right_leg");
        ModelPart lLeg = root.getChild("left_leg");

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

        this.jacket = body.getChild("jacket");
        this.rightSleeve = rArm.getChild("right_sleeve");
        this.leftSleeve = lArm.getChild("left_sleeve");
        this.rightPants = rLeg.getChild("right_pants");
        this.leftPants = lLeg.getChild("left_pants");
        this.animalEarLeft = head.getChild("animal_ear_left");
        this.animalEarRight = head.getChild("animal_ear_right");
        this.animalTail = body.getChild("animal_tail");
        this.animalTailTip = this.animalTail.getChild("animal_tail_tip");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.getChild("head");
        PartDefinition body = root.getChild("body");
        PartDefinition rArm = root.getChild("right_arm");
        PartDefinition lArm = root.getChild("left_arm");
        PartDefinition rLeg = root.getChild("right_leg");
        PartDefinition lLeg = root.getChild("left_leg");

        // Детали оригинального кота Бори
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

        // Полный 2-й слой стандартного скина игрока (для встроенных человечков и HumanPlayerMobs)
        CubeDeformation outer = new CubeDeformation(0.25F);
        body.addOrReplaceChild(
                "jacket",
                CubeListBuilder.create().texOffs(16, 32).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, outer),
                PartPose.ZERO
        );
        rArm.addOrReplaceChild(
                "right_sleeve",
                CubeListBuilder.create().texOffs(40, 32).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, outer),
                PartPose.ZERO
        );
        lArm.addOrReplaceChild(
                "left_sleeve",
                CubeListBuilder.create().texOffs(48, 48).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, outer),
                PartPose.ZERO
        );
        rLeg.addOrReplaceChild(
                "right_pants",
                CubeListBuilder.create().texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, outer),
                PartPose.ZERO
        );
        lLeg.addOrReplaceChild(
                "left_pants",
                CubeListBuilder.create().texOffs(0, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, outer),
                PartPose.ZERO
        );

        // Ушки и хвост для встроенных человечков (лежат в свободной зоне 56..64, 16..36)
        head.addOrReplaceChild(
                "animal_ear_left",
                CubeListBuilder.create().texOffs(56, 16).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 3.0F, 1.0F),
                PartPose.offset(2.4F, -8.0F, 0.0F)
        );
        head.addOrReplaceChild(
                "animal_ear_right",
                CubeListBuilder.create().texOffs(56, 21).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 3.0F, 1.0F),
                PartPose.offset(-2.4F, -8.0F, 0.0F)
        );
        PartDefinition animalTailDef = body.addOrReplaceChild(
                "animal_tail",
                CubeListBuilder.create().texOffs(56, 26).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, 10.5F, 2.0F)
        );
        animalTailDef.addOrReplaceChild(
                "animal_tail_tip",
                CubeListBuilder.create().texOffs(56, 32).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, 0.0F, 1.9F)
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

        String skin = state.skinId == null ? "borya" : state.skinId;
        boolean isClassicCat = "borya".equals(skin);
        boolean isCustom = skin.startsWith("custom:");

        // 2-й слой игрока включён для всех человечков и кастомных скинов, выключен для классического кота
        this.hat.visible = !isClassicCat;
        this.jacket.visible = !isClassicCat;
        this.rightSleeve.visible = !isClassicCat;
        this.leftSleeve.visible = !isClassicCat;
        this.rightPants.visible = !isClassicCat;
        this.leftPants.visible = !isClassicCat;

        // Огромные кошачьи 3D-глаза и классические уши/хвост только на классическом Боре
        this.earLeft.visible = isClassicCat;
        this.earRight.visible = isClassicCat;
        this.leftEyeBg.visible = isClassicCat;
        this.rightEyeBg.visible = isClassicCat;
        this.tail.visible = isClassicCat;

        // Для встроенных человечков включаем аккуратные ушки и хвост из свободной зоны UV
        boolean showAnimalEars = !isClassicCat && !isCustom;
        this.animalEarLeft.visible = showAnimalEars;
        this.animalEarRight.visible = showAnimalEars;
        this.animalTail.visible = showAnimalEars;
        this.animalTailTip.visible = showAnimalEars;

        float wave1 = (float) Math.sin(state.ageInTicks * 0.15F);
        float wave2 = (float) Math.sin(state.ageInTicks * 0.15F - 0.9F);
        float amp = (state.moodCode == 1 || state.happyJump) ? 0.52F : (state.curiousInspect ? 0.32F : 0.20F);
        float earRoll = switch (state.moodCode) {
            case 2 -> 0.55F;
            case 3 -> 0.32F;
            case 1 -> -0.12F + wave1 * 0.08F;
            case 5 -> -0.08F;
            default -> 0.05F;
        };

        if (!isClassicCat) {
            this.leftPupil.visible = false;
            this.rightPupil.visible = false;
            this.leftTopLid.visible = false;
            this.rightTopLid.visible = false;
            this.leftBotLid.visible = false;
            this.rightBotLid.visible = false;

            if (showAnimalEars) {
                this.animalEarLeft.x = 2.4F;
                this.animalEarRight.x = -2.4F;
                this.animalEarLeft.y = -8.0F;
                this.animalEarRight.y = -8.0F;
                this.animalEarLeft.xScale = 1.0F;
                this.animalEarRight.xScale = 1.0F;
                this.animalEarLeft.yScale = 1.0F;
                this.animalEarRight.yScale = 1.0F;
                this.animalTail.xScale = 1.0F;
                this.animalTail.yScale = 1.0F;
                this.animalTail.zScale = 1.25F;
                this.animalTailTip.visible = true;

                switch (skin) {
                    case "rabbit" -> {
                        this.animalEarLeft.yScale = 1.85F;
                        this.animalEarRight.yScale = 1.85F;
                        this.animalEarLeft.xScale = 0.85F;
                        this.animalEarRight.xScale = 0.85F;
                        this.animalTail.zScale = 0.80F;
                        this.animalTailTip.visible = false;
                    }
                    case "panda", "sheep" -> {
                        this.animalEarLeft.x = 3.2F;
                        this.animalEarRight.x = -3.2F;
                        this.animalEarLeft.y = -7.2F;
                        this.animalEarRight.y = -7.2F;
                        this.animalEarLeft.yScale = 0.80F;
                        this.animalEarRight.yScale = 0.80F;
                        this.animalTail.zScale = 0.75F;
                        this.animalTailTip.visible = false;
                    }
                    case "cow" -> {
                        this.animalEarLeft.x = 3.0F;
                        this.animalEarRight.x = -3.0F;
                        this.animalEarLeft.xScale = 0.70F;
                        this.animalEarRight.xScale = 0.70F;
                    }
                    case "fox", "wolf" -> {
                        this.animalTail.xScale = 1.20F;
                        this.animalTail.yScale = 1.20F;
                        this.animalTail.zScale = 1.60F;
                    }
                    default -> {
                    }
                }
                this.animalEarLeft.zRot = earRoll;
                this.animalEarRight.zRot = -earRoll;
                this.animalTail.yRot = wave1 * amp;
                this.animalTailTip.yRot = wave2 * amp * 1.2F;
                this.animalTail.xRot = state.moodCode == 2 ? -0.38F : (state.sittingPose ? 0.15F : 0.40F);
            }
            return;
        }

        // Классический кот Боря: хвост, уши, зрачки, веки
        this.tail.yRot = wave1 * amp;
        this.tailTip.yRot = wave2 * amp * 1.2F;
        this.tail.xRot = state.moodCode == 2 ? -0.38F : (state.sittingPose ? 0.15F : 0.40F);
        this.tailTip.xRot = state.moodCode == 2 ? -0.25F : 0.22F;

        this.earLeft.zRot = earRoll;
        this.earRight.zRot = -earRoll;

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
