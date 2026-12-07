package dev.sgcommand.client;

import dev.sgcommand.gate.GateState;
import dev.sgcommand.gate.Glyphs;
import dev.sgcommand.menu.DhdMenu;
import dev.sgcommand.network.CloseGatePayload;
import dev.sgcommand.network.DialPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Dialing screen. Left: the DHD itself, 38 glyph keys in two rings around the big dial button.
 * Right: this gate's address, live status, the address being entered, and an address book.
 */
public class DhdScreen extends AbstractContainerScreen<DhdMenu> {
    private static final int PANEL_X = 226;
    private static final int DHD_CENTER = 112;
    private static final int BOOK_ROWS = 5;

    private final List<Integer> entered = new ArrayList<>();
    private final Map<Integer, Button> glyphButtons = new HashMap<>();
    private Button dialButton;

    public DhdScreen(DhdMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 340;
        imageHeight = 224;
    }

    @Override
    protected void init() {
        super.init();
        glyphButtons.clear();
        int cx = leftPos + DHD_CENTER;
        int cy = topPos + DHD_CENTER;

        for (int g = 1; g < Glyphs.COUNT; g++) {
            boolean outer = g <= 19;
            int index = outer ? g - 1 : g - 20;
            double radius = outer ? 92 : 62;
            double angle = -Math.PI / 2 + index * (2 * Math.PI / 19) + (outer ? 0 : Math.PI / 19);
            int bx = (int) Math.round(cx + Math.cos(angle) * radius) - 9;
            int by = (int) Math.round(cy + Math.sin(angle) * radius) - 9;
            int glyph = g;
            Button b = addRenderableWidget(Button.builder(Component.literal(Integer.toString(g)), btn -> press(glyph))
                    .bounds(bx, by, 18, 18).build());
            glyphButtons.put(g, b);
        }

        dialButton = addRenderableWidget(Button.builder(Component.translatable("sgcommand.dhd.dial"), b -> dial())
                .bounds(cx - 22, cy - 14, 44, 28)
                .tooltip(Tooltip.create(Component.translatable("sgcommand.dhd.dial.tooltip")))
                .build());

        int px = leftPos + PANEL_X;
        addRenderableWidget(Button.builder(Component.translatable("sgcommand.dhd.clear"), b -> {
            entered.clear();
            refresh();
        }).bounds(px, topPos + 98, 50, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("sgcommand.dhd.close"),
                b -> PacketDistributor.sendToServer(new CloseGatePayload(menu.dhdPos)))
                .bounds(px + 54, topPos + 98, 56, 18)
                .tooltip(Tooltip.create(Component.translatable("sgcommand.dhd.close.tooltip")))
                .build());

        int y = topPos + 136;
        for (int i = 0; i < Math.min(BOOK_ROWS, menu.book.size()); i++) {
            DhdMenu.BookEntry entry = menu.book.get(i);
            Component tip = Component.literal(Glyphs.format(entry.address())).append("\n").append(entry.detail());
            addRenderableWidget(Button.builder(entry.label(), b -> {
                entered.clear();
                entered.addAll(entry.address());
                refresh();
            }).bounds(px, y, 110, 16)
                    .tooltip(Tooltip.create(tip))
                    .build());
            y += 18;
        }
        refresh();
    }

    private void press(int glyph) {
        if (entered.size() < Glyphs.ADDRESS_LENGTH && !entered.contains(glyph)) {
            entered.add(glyph);
            refresh();
        }
    }

    private void dial() {
        if (entered.size() == Glyphs.ADDRESS_LENGTH) {
            PacketDistributor.sendToServer(new DialPayload(menu.dhdPos, List.copyOf(entered)));
            entered.clear();
            refresh();
        }
    }

    private void refresh() {
        boolean full = entered.size() >= Glyphs.ADDRESS_LENGTH;
        glyphButtons.forEach((g, b) -> b.active = !full && !entered.contains(g));
        if (dialButton != null) {
            dialButton.active = full;
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xF0161A20);
        g.renderOutline(x, y, imageWidth, imageHeight, 0xFF5A6472);
        // DHD console: concentric rings behind the glyph keys.
        int cx = x + DHD_CENTER;
        int cy = y + DHD_CENTER;
        drawRing(g, cx, cy, 104, 80, 0xFF3A3530);
        drawRing(g, cx, cy, 76, 48, 0xFF2E2A26);
        drawRing(g, cx, cy, 30, 0, 0xFF5A1A12);
        g.fill(x + PANEL_X - 6, y + 6, x + PANEL_X - 5, y + imageHeight - 6, 0xFF3A4350);
    }

    /** Filled annulus drawn row by row (GuiGraphics has no circle primitive). */
    private static void drawRing(GuiGraphics g, int cx, int cy, int outer, int inner, int color) {
        for (int dy = -outer; dy <= outer; dy++) {
            int xo = (int) Math.sqrt((double) outer * outer - (double) dy * dy);
            if (Math.abs(dy) < inner) {
                int xi = (int) Math.sqrt((double) inner * inner - (double) dy * dy);
                g.fill(cx - xo, cy + dy, cx - xi, cy + dy + 1, color);
                g.fill(cx + xi, cy + dy, cx + xo, cy + dy + 1, color);
            } else {
                g.fill(cx - xo, cy + dy, cx + xo, cy + dy + 1, color);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        int x = PANEL_X;
        g.drawString(font, title, x, 8, 0xFFE0E6EE, false);

        g.drawString(font, Component.translatable("sgcommand.dhd.this_gate"), x, 24, 0xFF8894A3, false);
        g.drawString(font, Glyphs.format(menu.localAddress), x, 34, 0xFF7FD4FF, false);

        GateState state = menu.getGateState();
        int stateColor = switch (state) {
            case IDLE -> 0xFFA0A8B0;
            case DIALING -> 0xFFFFB347;
            case FAILED -> 0xFFFF5555;
            case OPENING, OPEN -> 0xFF55FFAA;
            case CLOSING -> 0xFF88AACC;
        };
        g.drawString(font, Component.translatable("sgcommand.dhd.status").append(state.displayName()), x, 50, stateColor, false);
        g.drawString(font, Component.translatable("sgcommand.dhd.chevrons", menu.getChevrons()), x, 60, 0xFFFFB347, false);
        if (state == GateState.OPEN || state == GateState.OPENING) {
            Component dir = Component.translatable(menu.isOutgoing() ? "sgcommand.dhd.outgoing" : "sgcommand.dhd.incoming");
            g.drawString(font, Component.translatable("sgcommand.dhd.remaining", menu.getSecondsRemaining()).append(" ").append(dir), x, 70, 0xFF55FFAA, false);
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Glyphs.ADDRESS_LENGTH; i++) {
            if (i > 0) {
                sb.append('-');
            }
            sb.append(i < entered.size() ? Integer.toString(entered.get(i)) : "_");
        }
        g.drawString(font, Component.translatable("sgcommand.dhd.entered"), x, 80, 0xFF8894A3, false);
        g.drawString(font, sb.toString(), x + 46, 80, 0xFFFFFFFF, false);

        g.drawString(font, Component.translatable("sgcommand.dhd.address_book"), x, 124, 0xFF8894A3, false);
        if (menu.book.isEmpty()) {
            g.drawString(font, Component.translatable("sgcommand.dhd.no_gates"), x, 138, 0xFF606870, false);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }
}
