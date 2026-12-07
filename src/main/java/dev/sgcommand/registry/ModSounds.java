package dev.sgcommand.registry;

import dev.sgcommand.SGCommand;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Every sound the mod plays. Each one is our own sound event with its own subtitle; for now
 * assets/sgcommand/sounds.json points them at retuned vanilla sounds, so a resource pack (or a
 * later version with original audio) can replace any of them without touching code.
 */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, SGCommand.MODID);

    // Stargate, DHD and iris
    public static final DeferredHolder<SoundEvent, SoundEvent> GATE_DIAL = register("gate.dial");
    public static final DeferredHolder<SoundEvent, SoundEvent> GATE_CHEVRON = register("gate.chevron");
    public static final DeferredHolder<SoundEvent, SoundEvent> GATE_OPEN = register("gate.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> GATE_FAIL = register("gate.fail");
    public static final DeferredHolder<SoundEvent, SoundEvent> GATE_CLOSE = register("gate.close");
    public static final DeferredHolder<SoundEvent, SoundEvent> GATE_TRAVEL = register("gate.travel");
    public static final DeferredHolder<SoundEvent, SoundEvent> GATE_IRIS_IMPACT = register("gate.iris_impact");
    public static final DeferredHolder<SoundEvent, SoundEvent> IRIS_CLOSE = register("iris.close");
    public static final DeferredHolder<SoundEvent, SoundEvent> IRIS_OPEN = register("iris.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> IRIS_INSTALL = register("iris.install");
    public static final DeferredHolder<SoundEvent, SoundEvent> DHD_PRESS = register("dhd.press");

    // Weapons and gear
    public static final DeferredHolder<SoundEvent, SoundEvent> GUN_FIRE = register("gun.fire");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUN_RELOAD = register("gun.reload");
    public static final DeferredHolder<SoundEvent, SoundEvent> WEAPON_EMPTY = register("weapon.empty");
    public static final DeferredHolder<SoundEvent, SoundEvent> STAFF_FIRE = register("staff.fire");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZAT_FIRE = register("zat.fire");
    public static final DeferredHolder<SoundEvent, SoundEvent> HAND_DEVICE = register("hand_device.blast");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHIELD_BLOCK = register("shield.block");
    public static final DeferredHolder<SoundEvent, SoundEvent> C4_ARM = register("c4.arm");
    public static final DeferredHolder<SoundEvent, SoundEvent> DETONATOR_CLICK = register("detonator.click");
    public static final DeferredHolder<SoundEvent, SoundEvent> GDO_TRANSMIT = register("gdo.transmit");

    // Items, blocks and skills
    public static final DeferredHolder<SoundEvent, SoundEvent> CARTOUCHE_READ = register("cartouche.read");
    public static final DeferredHolder<SoundEvent, SoundEvent> TOME_READ = register("tome.read");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESEARCH_WORKING = register("research.working");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESEARCH_DONE = register("research.done");
    public static final DeferredHolder<SoundEvent, SoundEvent> INFIRMARY_HEAL = register("infirmary.heal");
    public static final DeferredHolder<SoundEvent, SoundEvent> ELEVATOR = register("elevator.move");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKILL_LEVEL_UP = register("skill.level_up");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKILL_PERK = register("skill.perk");

    // Creatures
    public static final DeferredHolder<SoundEvent, SoundEvent> JAFFA_AMBIENT = register("jaffa.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> JAFFA_HURT = register("jaffa.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> JAFFA_DEATH = register("jaffa.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNAS_AMBIENT = register("unas.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNAS_HURT = register("unas.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNAS_DEATH = register("unas.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOAULD_AMBIENT = register("goauld.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOAULD_HURT = register("goauld.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOAULD_DEATH = register("goauld.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOAULD_SUMMON = register("goauld.summon");

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(SGCommand.id(name)));
    }

    private ModSounds() {}
}
