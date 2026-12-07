package dev.sgcommand.combat;

import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Instant-hit shooting (SCOPE decision 4): a ray from the shooter's eyes that stops at the first
 * solid block or entity. A line of particles shows the shot.
 */
public final class Hitscan {
    /** Where the shot being resolved hit; the Headhunter perk reads it while damage is applied. */
    @Nullable
    public static Vec3 currentHit;

    /** Result of a trace: where it ended and what entity (if any) it hit. */
    public record Shot(Vec3 from, Vec3 end, @Nullable Entity entity) {}

    private Hitscan() {}

    public static Shot trace(LivingEntity shooter, Vec3 from, Vec3 direction, double range) {
        Vec3 end = from.add(direction.normalize().scale(range));
        BlockHitResult block = shooter.level().clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter));
        if (block.getType() != HitResult.Type.MISS) {
            end = block.getLocation();
        }
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(shooter, from, end, new AABB(from, end).inflate(1.0),
                e -> !e.isSpectator() && e.isPickable() && e != shooter && !e.isPassengerOfSameVehicle(shooter),
                from.distanceToSqr(end));
        if (hit != null) {
            return new Shot(from, hit.getLocation(), hit.getEntity());
        }
        return new Shot(from, end, null);
    }

    /** A direction nudged randomly by up to about {@code degrees}. */
    public static Vec3 spread(Vec3 direction, float degrees, RandomSource random) {
        if (degrees <= 0) {
            return direction.normalize();
        }
        double s = Math.toRadians(degrees);
        return direction.normalize().add(random.triangle(0, s), random.triangle(0, s), random.triangle(0, s)).normalize();
    }

    /** Applies damage ignoring the target's hurt cooldown, so fast-firing weapons land every shot. */
    public static boolean damage(Entity target, DamageSource source, float amount, Vec3 at) {
        target.invulnerableTime = 0;
        currentHit = at;
        try {
            return target.hurt(source, amount);
        } finally {
            currentHit = null;
        }
    }

    /** Particles along the shot, one every {@code step} blocks, plus a small burst at the end. */
    public static void tracer(ServerLevel level, Shot shot, ParticleOptions particle, double step, ParticleOptions impact) {
        Vec3 d = shot.end().subtract(shot.from());
        double len = d.length();
        Vec3 dir = d.normalize();
        // Start a little way out so the trail doesn't cover the shooter's own view.
        for (double t = 2.0; t < len; t += step) {
            Vec3 p = shot.from().add(dir.scale(t));
            level.sendParticles(particle, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        level.sendParticles(impact, shot.end().x, shot.end().y, shot.end().z, 4, 0.05, 0.05, 0.05, 0.02);
    }
}
