package com.borya.client.renderer;

import com.borya.BoryaMod;
import com.borya.client.model.BoryaModel;
import com.borya.entity.BoryaEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

public class BoryaRenderer extends HumanoidMobRenderer<BoryaEntity, HumanoidRenderState, BoryaModel> {

    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(BoryaMod.MOD_ID, "textures/entity/borya.png");

    public BoryaRenderer(EntityRendererProvider.Context context) {
        super(context, new BoryaModel(context.bakeLayer(BoryaModel.LAYER_LOCATION)), 0.5F);
    }

    @Override
    public HumanoidRenderState createRenderState() {
        return new HumanoidRenderState();
    }

    @Override
    public Identifier getTextureLocation(HumanoidRenderState renderState) {
        return TEXTURE;
    }
}
