package ru.longhorse.mod.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.components.Button;
import ru.longhorse.mod.network.ModNetwork;

public class LongHorseScreen extends Screen {
    private final int entityId;
    private int left;
    private int top;
    public LongHorseScreen(int entityId) { super(Component.literal("Длинная лошадь")); this.entityId = entityId; }

    @Override protected void init() {
        left = (width - 236) / 2;
        top = (height - 218) / 2;
        addRenderableWidget(Button.builder(Component.literal("Погладить"), b -> act(0)).bounds(left + 10, top + 36, 216, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Следовать за мной"), b -> act(1)).bounds(left + 10, top + 60, 216, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Стоять на месте"), b -> act(2)).bounds(left + 10, top + 84, 216, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Телепортировать ко мне"), b -> act(3)).bounds(left + 10, top + 108, 216, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Информация"), b -> act(4)).bounds(left + 10, top + 132, 216, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Защищать меня / выключить"), b -> act(5)).bounds(left + 10, top + 156, 216, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> onClose()).bounds(left + 10, top + 184, 216, 20).build());
    }
    private void act(int action) { ModNetwork.send(entityId, action); }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left, top, left + 236, top + 218, 0xE0202028);
        graphics.renderOutline(left, top, 236, 218, 0xFFB8B8C8);
        graphics.drawCenteredString(font, "Длинная лошадь", width / 2, top + 12, 0xFFE8E0D0);
        graphics.drawCenteredString(font, "Защита: ближайшие 24 блока", width / 2, top + 205, 0xFF9ACB91);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
    @Override public boolean isPauseScreen() { return false; }
}
