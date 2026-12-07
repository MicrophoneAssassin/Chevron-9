package dev.sgcommand.client;

import dev.sgcommand.SGCommand;
import dev.sgcommand.entity.JaffaEntity;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;

/** Draws a Jaffa with the zombie-shaped humanoid model, plus armor and the held staff. */
public class JaffaRenderer extends HumanoidMobRenderer<JaffaEntity, HumanoidModel<JaffaEntity>> {
    private static final ResourceLocation TEXTURE = SGCommand.id("textures/entity/jaffa.png");

    public JaffaRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.ZOMBIE)), 0.5f);
        addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidArmorModel<>(ctx.bakeLayer(ModelLayers.ZOMBIE_INNER_ARMOR)),
                new HumanoidArmorModel<>(ctx.bakeLayer(ModelLayers.ZOMBIE_OUTER_ARMOR)),
                ctx.getModelManager()));
    }

    @Override
    public ResourceLocation getTextureLocation(JaffaEntity entity) {
        return TEXTURE;
    }
}
