package com.borya.client.renderer;

import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

public class BoryaRenderState extends HumanoidRenderState {
    public int moodCode;
    public float blinkProgress;
    public boolean sleepingOnBed;
    public boolean curiousInspect;
    public boolean sittingPose;
    public boolean happyJump;
    public float headTilt;
    public float eyeLookX;
    public float eyeLookY;
    public String skinId = "borya";
    public int dyeColor = -1;
    public int dyeSpinTicks = 0;
}
