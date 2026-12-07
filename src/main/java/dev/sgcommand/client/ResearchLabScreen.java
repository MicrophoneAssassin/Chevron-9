package dev.sgcommand.client;

import dev.sgcommand.research.ResearchLabBlockEntity;
import dev.sgcommand.research.ResearchLabMenu;
import dev.sgcommand.research.ResearchRecipes;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Research lab: artifact and naquadah on the left, a progress bar, the result on the right. */
public class ResearchLabScreen extends AbstractContainerScreen<ResearchLabMenu> {
    private static final int PANEL = 0xFF2B3440;
    private static final int PANEL_EDGE = 0xFF5D7186;
    private static final int SLOT = 0xFF151A21;
    private static final int SLOT_EDGE = 0xFF6F8296;
    private static final int BAR = 0xFF7FD4FF;

    public ResearchLabScreen(ResearchLabMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = 166;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, PANEL_EDGE);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, PANEL);
        for (int i = 0; i < menu.slots.size(); i++) {
            var s = menu.slots.get(i);
            int size = i == ResearchLabBlockEntity.SLOT_OUTPUT ? 22 : 18;
            int off = (size - 16) / 2;
            g.fill(x + s.x - off - 1, y + s.y - off - 1, x + s.x - off + size - 1, y + s.y - off + size - 1, SLOT_EDGE);
            g.fill(x + s.x - off, y + s.y - off, x + s.x - off + size - 2, y + s.y - off + size - 2, SLOT);
        }
        // Progress bar between the inputs and the output.
        int bx = x + 68;
        int by = y + 40;
        int bw = 40;
        g.fill(bx - 1, by - 1, bx + bw + 1, by + 7, SLOT_EDGE);
        g.fill(bx, by, bx + bw, by + 6, SLOT);
        int filled = menu.progress() * bw / ResearchRecipes.TIME;
        if (filled > 0) {
            g.fill(bx, by, bx + filled, by + 6, BAR);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, titleLabelX, titleLabelY, 0xFFE0E6EE, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFF8894A3, false);
        g.drawString(font, Component.translatable("sgcommand.lab.artifact"), 8, ResearchLabMenu.ARTIFACT_Y + 4, 0xFF8894A3, false);
        g.drawString(font, Component.translatable("sgcommand.lab.power"), 8, ResearchLabMenu.FUEL_Y + 4, 0xFF8894A3, false);
        ResearchLabBlockEntity.Status status = menu.status();
        Component line = Component.translatable("sgcommand.lab.status." + status.name().toLowerCase(Locale.ROOT));
        int color = status == ResearchLabBlockEntity.Status.RESEARCHING ? 0xFF7FD4FF
                : status == ResearchLabBlockEntity.Status.IDLE ? 0xFF8894A3 : 0xFFE0A050;
        g.drawString(font, line, 68, 24, color, false);
    }
}
