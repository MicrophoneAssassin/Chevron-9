package dev.sgcommand.item;

import dev.sgcommand.registry.ModSounds;
import dev.sgcommand.gate.Glyphs;
import dev.sgcommand.gate.KnownAddresses;
import dev.sgcommand.gate.Planet;
import dev.sgcommand.skill.Skill;
import dev.sgcommand.skill.SkillManager;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A cartouche with a gate address carved into it. Reading it (right-click) adds the planet to
 * every DHD's address book, for everyone in the world, and uses the cartouche up.
 */
public class CartoucheItem extends Item {
    private final Planet planet;

    public CartoucheItem(Planet planet, Properties properties) {
        super(properties);
        this.planet = planet;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer sp)) {
            return InteractionResultHolder.success(stack);
        }
        if (KnownAddresses.learnAndAnnounce(sp.server, planet, sp.getDisplayName(), "sgcommand.message.cartouche_read")) {
            SkillManager.addXp(sp, Skill.XENOARCHAEOLOGY, 60);
            level.playSound(null, player.blockPosition(), ModSounds.CARTOUCHE_READ.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
            stack.consume(1, player);
        } else {
            player.displayClientMessage(Component.translatable("sgcommand.message.address_known", planet.displayName(),
                    Glyphs.format(planet.address())), true);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("sgcommand.item.cartouche.hint").withStyle(ChatFormatting.GRAY));
    }
}
