package dev.sgcommand.client;

import dev.sgcommand.network.BuyPerkPayload;
import dev.sgcommand.skill.ModAttachments;
import dev.sgcommand.skill.Perk;
import dev.sgcommand.skill.PlayerSkills;
import dev.sgcommand.skill.Skill;
import dev.sgcommand.skill.SkillMath;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Skill screen (default key K). Left: one tab per skill with its level. Right: the selected
 * skill's level, XP bar, free perk points and its three perks with a button to buy the next rank.
 */
public class SkillScreen extends Screen {
    private static final int WIDTH = 330;
    private static final int HEIGHT = 206;
    private static final int TAB_W = 104;
    private static final int PERK_TOP = 96;
    private static final int PERK_ROW = 34;

    private Skill selected = Skill.MARKSMANSHIP;
    private final List<Button> tabs = new ArrayList<>();
    private final List<Button> buyButtons = new ArrayList<>();
    private int left;
    private int top;

    public SkillScreen() {
        super(Component.translatable("sgcommand.skills.title"));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        tabs.clear();
        buyButtons.clear();
        Skill[] skills = Skill.values();
        for (int i = 0; i < skills.length; i++) {
            Skill skill = skills[i];
            Button tab = addRenderableWidget(Button.builder(skill.displayName(), b -> select(skill))
                    .bounds(left + 8, top + 24 + i * 24, TAB_W, 20)
                    .tooltip(Tooltip.create(skill.description()))
                    .build());
            tabs.add(tab);
        }
        for (int i = 0; i < 3; i++) {
            int row = i;
            Button buy = addRenderableWidget(Button.builder(Component.literal("+"), b -> buy(row))
                    .bounds(left + WIDTH - 30, top + PERK_TOP + i * PERK_ROW + 4, 20, 20)
                    .build());
            buyButtons.add(buy);
        }
        refresh();
    }

    private void select(Skill skill) {
        selected = skill;
        refresh();
    }

    private void buy(int row) {
        List<Perk> perks = selected.perks();
        if (row < perks.size()) {
            PacketDistributor.sendToServer(new BuyPerkPayload(perks.get(row).id()));
        }
    }

    private PlayerSkills skills() {
        Player player = Minecraft.getInstance().player;
        return player != null ? player.getData(ModAttachments.SKILLS) : new PlayerSkills();
    }

    /** Updates tab states and buy buttons from the latest synced data. */
    private void refresh() {
        PlayerSkills data = skills();
        int cap = SkillMath.clientLevelCap;
        Skill[] all = Skill.values();
        for (int i = 0; i < tabs.size(); i++) {
            tabs.get(i).active = all[i] != selected;
            tabs.get(i).setMessage(Component.translatable("sgcommand.skills.tab", all[i].displayName(), data.level(all[i], cap)));
        }
        List<Perk> perks = selected.perks();
        int free = data.freePoints(selected, cap);
        int level = data.level(selected, cap);
        for (int i = 0; i < buyButtons.size(); i++) {
            Button b = buyButtons.get(i);
            if (i >= perks.size()) {
                b.visible = false;
                continue;
            }
            Perk perk = perks.get(i);
            int rank = data.rank(perk);
            b.visible = true;
            Component tip;
            if (rank >= Perk.MAX_RANK) {
                b.active = false;
                tip = Component.translatable("sgcommand.skills.maxed");
            } else {
                int needed = Perk.levelForRank(rank + 1);
                b.active = free > 0 && level >= needed;
                tip = Component.translatable("sgcommand.skills.next_rank", rank + 1, needed, perk.description(rank + 1));
            }
            b.setTooltip(Tooltip.create(tip));
        }
    }

    @Override
    public void tick() {
        refresh();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        PlayerSkills data = skills();
        int cap = SkillMath.clientLevelCap;
        g.drawCenteredString(font, title, left + WIDTH / 2, top + 8, 0xFFFFFF);

        int px = left + TAB_W + 18;
        int pw = WIDTH - TAB_W - 26;
        int level = data.level(selected, cap);
        g.drawString(font, selected.displayName().copy().withStyle(ChatFormatting.BOLD), px, top + 26, selected.color | 0xFF000000);
        g.drawString(font, Component.translatable("sgcommand.skills.level", level, cap), px + pw - font.width(
                Component.translatable("sgcommand.skills.level", level, cap)), top + 26, 0xFFFFFF);
        g.drawWordWrap(font, selected.description(), px, top + 38, pw, 0xA0A0A0);

        // XP bar.
        int barY = top + 62;
        g.fill(px, barY, px + pw, barY + 8, 0xFF202020);
        if (level >= cap) {
            g.fill(px + 1, barY + 1, px + pw - 1, barY + 7, selected.color | 0xFF000000);
            g.drawCenteredString(font, Component.translatable("sgcommand.skills.max_level"), px + pw / 2, barY + 11, 0xFFD700);
        } else {
            double into = SkillMath.xpIntoLevel(data.xp(selected), cap);
            int need = SkillMath.xpToNext(level);
            int fill = (int) Math.round((pw - 2) * Math.min(1.0, into / need));
            g.fill(px + 1, barY + 1, px + 1 + fill, barY + 7, selected.color | 0xFF000000);
            g.drawCenteredString(font, Component.translatable("sgcommand.skills.xp", (int) into, need), px + pw / 2, barY + 11, 0xC0C0C0);
        }

        int free = data.freePoints(selected, cap);
        Component points = free > 0
                ? Component.translatable("sgcommand.skills.points", free).withStyle(ChatFormatting.GREEN)
                : Component.translatable("sgcommand.skills.next_point", SkillMath.nextPointLevel(level)).withStyle(ChatFormatting.GRAY);
        g.drawString(font, points, px, top + 84, 0xFFFFFF);

        List<Perk> perks = selected.perks();
        for (int i = 0; i < perks.size(); i++) {
            Perk perk = perks.get(i);
            int rank = data.rank(perk);
            int y = top + PERK_TOP + i * PERK_ROW;
            g.fill(px - 2, y, px + pw + 2, y + PERK_ROW - 3, 0x60000000);
            g.drawString(font, perk.displayName(), px + 2, y + 4, rank > 0 ? 0xFFFFFF : 0xB0B0B0);
            StringBuilder pips = new StringBuilder();
            for (int r = 1; r <= Perk.MAX_RANK; r++) {
                pips.append(r <= rank ? '■' : '□');
            }
            g.drawString(font, pips.toString(), px + pw - 60, y + 4, rank > 0 ? selected.color | 0xFF000000 : 0x808080);
            g.drawString(font, perk.description(Math.max(1, rank)), px + 2, y + 16, 0x909090);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        g.fill(left, top, left + WIDTH, top + HEIGHT, 0xE0101418);
        g.renderOutline(left, top, WIDTH, HEIGHT, 0xFF5A6A7A);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
