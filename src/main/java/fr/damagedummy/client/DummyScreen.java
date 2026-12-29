package fr.damagedummy.client;

import fr.damagedummy.DummyScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;

public class DummyScreen extends HandledScreen<DummyScreenHandler> {
    public DummyScreen(DummyScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = 222;
        playerInventoryTitleY = 129;
    }

    @Override
    protected void init() {
        super.init();
        addButton("damagedummy.button.heal", 0, x + 32);
        addButton("damagedummy.button.reset", 1, x + 101);
    }

    private void addButton(String key, int id, int left) {
        addDrawableChild(ButtonWidget.builder(Text.translatable(key),
                        b -> client.interactionManager.clickButton(handler.syncId, id))
                .dimensions(left, y + 102, 66, 20).build());
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        context.fill(x, y, x + backgroundWidth, y + backgroundHeight, 0xFFC6C6C6);
        for (Slot slot : handler.slots)
            context.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0xFF8B8B8B);
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        super.drawForeground(context, mouseX, mouseY);
        if (handler.dummy == null) return;
        int line = 22;
        for (Text text : handler.dummy.statsLines()) {
            context.drawText(textRenderer, text, 32, line, 0x303030, false);
            line += 12;
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
