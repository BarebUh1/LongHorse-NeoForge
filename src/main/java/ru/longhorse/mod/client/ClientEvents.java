package ru.longhorse.mod.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import ru.longhorse.mod.LongHorseMod;
import ru.longhorse.mod.ModEntities;

@EventBusSubscriber(modid = LongHorseMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientEvents {
    @net.neoforged.bus.api.SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.LONG_HORSE.get(), LongHorseRenderer::new);
    }
    public static class LongHorseRenderer extends MobRenderer<ru.longhorse.mod.LongHorseEntity, HumanoidModel<ru.longhorse.mod.LongHorseEntity>> {
        private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/steve.png");
        public LongHorseRenderer(EntityRendererProvider.Context context) { super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.45F); }
        @Override public ResourceLocation getTextureLocation(ru.longhorse.mod.LongHorseEntity entity) { return TEXTURE; }
        @Override protected void scale(ru.longhorse.mod.LongHorseEntity entity, com.mojang.blaze3d.vertex.PoseStack poseStack, float partialTickTime) { poseStack.scale(0.75F, 1.8F, 0.75F); }
    }
}
