package ru.longhorse.mod.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import ru.longhorse.mod.LongHorseEntity;
import ru.longhorse.mod.LongHorseMod;
import ru.longhorse.mod.ModEntities;

@EventBusSubscriber(modid = LongHorseMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientEvents {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            LongHorseMod.MOD_ID, "textures/entity/long_horse.png");
    private ClientEvents() {}

    @net.neoforged.bus.api.SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(LongHorseModel.LAYER, LongHorseModel::createBodyLayer);
    }

    @net.neoforged.bus.api.SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.LONG_HORSE.get(), LongHorseRenderer::new);
    }

    public static class LongHorseRenderer extends MobRenderer<LongHorseEntity, LongHorseModel> {
        public LongHorseRenderer(EntityRendererProvider.Context context) {
            super(context, new LongHorseModel(context.bakeLayer(LongHorseModel.LAYER)), 0.0F);
        }

        @Override
        public ResourceLocation getTextureLocation(LongHorseEntity entity) {
            return TEXTURE;
        }

        @Override
        protected void scale(LongHorseEntity entity,
                             com.mojang.blaze3d.vertex.PoseStack poseStack,
                             float partialTickTime) {
            poseStack.scale(1.0F, 1.0F, 1.0F);
        }
    }
}
