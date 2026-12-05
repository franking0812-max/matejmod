package com.example.matejmod;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class MatejRenderer extends HumanoidMobRenderer<MatejEntity, PlayerModel<MatejEntity>> {
    // Uses the default Steve skin. To use another skin, put a 64x64 PNG at
    // src/main/resources/assets/matejmod/textures/entity/matej.png and swap this line for:
    // ResourceLocation.fromNamespaceAndPath(MatejMod.MOD_ID, "textures/entity/matej.png")
    private static final ResourceLocation TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png");

    public MatejRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(MatejEntity entity) {
        return TEXTURE;
    }
}
