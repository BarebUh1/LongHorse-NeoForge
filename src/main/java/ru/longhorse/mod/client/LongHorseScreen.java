package ru.longhorse.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import ru.longhorse.mod.LongHorseEntity;
import ru.longhorse.mod.network.ModNetwork;

public class LongHorseScreen extends Screen {
    private final int entityId;
    private int left;
    private int top;

    public LongHorseScreen(int entityId) { super(Component.literal("Длинная лошадь")); this.entityId = entityId; }

    @Override protected void init() {
        left = (width - 220) / 2;
        top = (height - 242) / 2;
        addRenderableWidget(Button.builder(Component.literal("Погладить"), b -> act(0)).bounds(left + 10, top + 36, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Стоять на месте"), b -> act(2)).bounds(left + 10, top + 84, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Телепортировать ко мне"), b -> act(3)).bounds(left + 10, top + 108, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Информация"), b -> act(4)).bounds(left + 10, top + 132, 200, 20).build());
        LongHorseEntity horse = Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(entityId) instanceof LongHorseEntity h ? h : null;
        String followLabel = horse != null && horse.isFollowing() ? "Прекратить следование" : "Следовать за мной";
        addRenderableWidget(Button.builder(Component.literal(followLabel), b -> act(1)).bounds(left + 10, top + 60, 200, 20).build());
        String guardLabel = horse != null && horse.isGuarding() ? "Защита: ВКЛ" : "Защищать меня";
        addRenderableWidget(Button.builder(Component.literal(guardLabel), b -> act(5)).bounds(left + 10, top + 156, 200, 20).build());
        String flightLabel = horse != null && horse.isFlying() ? "Полёт: ВЫКЛ" : "Лететь за мной";
        addRenderableWidget(Button.builder(Component.literal(flightLabel), b -> act(6)).bounds(left + 10, top + 180, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> onClose()).bounds(left + 10, top + 208, 200, 20).build());
    }

    private void act(int action) { ModNetwork.send(entityId, action); }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left, top, left + 220, top + 238, 0xE0202028);
        graphics.renderOutline(left, top, 220, 238, 0xFFB8B8C8);
        graphics.drawCenteredString(font, "Длинная лошадь", width / 2, top + 12, 0xFFE8E0D0);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override public boolean isPauseScreen() { return false; }
}
