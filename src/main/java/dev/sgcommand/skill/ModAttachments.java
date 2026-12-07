package dev.sgcommand.skill;

import dev.sgcommand.SGCommand;
import java.util.function.Supplier;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, SGCommand.MODID);

    public static final Supplier<AttachmentType<PlayerSkills>> SKILLS = ATTACHMENTS.register("skills",
            () -> AttachmentType.builder(PlayerSkills::new).serialize(PlayerSkills.CODEC).copyOnDeath().build());

    private ModAttachments() {}
}
