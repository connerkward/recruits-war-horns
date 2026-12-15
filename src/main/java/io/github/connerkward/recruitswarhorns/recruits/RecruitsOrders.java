package io.github.connerkward.recruitswarhorns.recruits;

import com.talhanation.recruits.CommandEvents;
import com.talhanation.recruits.compat.musketmod.BlunderbussWeapon;
import com.talhanation.recruits.compat.musketmod.CrossbowWeapon;
import com.talhanation.recruits.compat.musketmod.IWeapon;
import com.talhanation.recruits.compat.musketmod.MusketBayonetWeapon;
import com.talhanation.recruits.compat.musketmod.MusketScopeWeapon;
import com.talhanation.recruits.compat.musketmod.MusketWeapon;
import com.talhanation.recruits.compat.musketmod.PistolWeapon;
import com.talhanation.recruits.config.RecruitsServerConfig;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import com.talhanation.recruits.entities.BowmanEntity;
import com.talhanation.recruits.entities.CrossBowmanEntity;
import com.talhanation.recruits.entities.HorsemanEntity;
import com.talhanation.recruits.entities.NomadEntity;
import com.talhanation.recruits.entities.RecruitShieldmanEntity;
import com.talhanation.recruits.util.FormationUtils;
import io.github.connerkward.recruitswarhorns.HornCall;
import io.github.connerkward.recruitswarhorns.HornService;
import io.github.connerkward.recruitswarhorns.HornsRegistry;
import io.github.connerkward.recruitswarhorns.logic.FormationPlanner;
import io.github.connerkward.recruitswarhorns.logic.FormationPlanner.Role;
import io.github.connerkward.recruitswarhorns.logic.FormationPlanner.Slot;
import io.github.connerkward.recruitswarhorns.logic.Hearing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Officer's calls on Villager Recruits 1.15.2 (All Rights Reserved; compile-only, never copied or patched):
 * kit-sorted ranks and rings come from our FormationPlanner and are applied with Recruits' own setHoldPos /
 * setFollowState(3) / ownerRot; the volley fires every ranged recruit in one tick through Recruits' own shot code.
 */
public final class RecruitsOrders {

    static final int VOLLEY_PRESENT_TICKS = 20;
    static final double VOLLEY_RANGE = 40, CHARGE_RANGE = 32, CONE_HALF = 50;

    /** A volley waiting for "Fire!". */
    record Volley(ServerLevel level, long fireAt, List<UUID> shooters, List<UUID> targets) {}
    private final List<Volley> pending = new ArrayList<>();

    // ------------------------------------------------------------------ hearing

    List<AbstractRecruitEntity> hearers(ServerPlayer p, double range) {
        AABB box = p.getBoundingBox().inflate(range);
        return p.serverLevel().getEntitiesOfClass(AbstractRecruitEntity.class, box,
                r -> r.isEffectedByCommand(p.getUUID()) && heard(p, r, range));
    }

    static boolean heard(ServerPlayer p, AbstractRecruitEntity r, double range) {
        double d = r.distanceTo(p);
        if (d > range) return false;
        return Hearing.hearsOrder(d, range, occluders(p.serverLevel(), p.getEyePosition(), r.getEyePosition()));
    }

    /** Solid full blocks on the straight line (sampled every half block), capped at MAX_OCCLUDERS + 1. */
    static int occluders(ServerLevel level, Vec3 a, Vec3 b) {
        int n = 0;
        BlockPos last = null;
        double len = a.distanceTo(b);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (double t = 0; t <= len; t += 0.5) {
            Vec3 v = a.lerp(b, len == 0 ? 0 : t / len);
            m.set(v.x, v.y, v.z);
            if (last != null && last.equals(m)) continue;
            last = m.immutable();
            if (!level.hasChunkAt(m)) continue;
            if (level.getBlockState(m).isCollisionShapeFullBlock(level, m) && ++n > Hearing.MAX_OCCLUDERS) break;
        }
        return n;
    }

    // ------------------------------------------------------------------ roles

    static Role role(AbstractRecruitEntity r) {
        if (r instanceof HorsemanEntity || r instanceof NomadEntity || r.getVehicle() instanceof AbstractHorse) return Role.HORSE;
        ItemStack main = r.getMainHandItem();
        if (r instanceof BowmanEntity || r instanceof CrossBowmanEntity || main.getItem() instanceof ProjectileWeaponItem
                || main.is(HornsRegistry.RANGED_WEAPONS)) return Role.RANGED;
        if (r instanceof RecruitShieldmanEntity || r.getOffhandItem().getItem() instanceof ShieldItem) return Role.SHIELD;
        if (main.is(HornsRegistry.PIKES)) return Role.PIKE;
        return Role.MELEE;
    }

    // ------------------------------------------------------------------ orders

    /** Issue {@code call}; returns how many recruits heard it. */
    public int order(ServerPlayer p, HornCall call, double range) {
        List<AbstractRecruitEntity> rs = hearers(p, range);
        if (rs.isEmpty()) return 0;
        for (AbstractRecruitEntity r : rs) {
            CommandEvents.checkPatrolLeaderState(r);
            if (r.getShouldMount() && call != HornCall.RALLY) r.setShouldMount(false);
        }
        switch (call) {
            case HOLD -> rs.forEach(r -> { r.clearTarget(); r.setFollowState(2); r.isInFormation = false; });
            case LINE -> line(p, rs);
            case RALLY -> rally(p, rs);
            case CHARGE -> charge(p, rs);
            case VOLLEY -> volley(p, rs);
        }
        return rs.size();
    }

    private void line(ServerPlayer p, List<AbstractRecruitEntity> rs) {
        List<Role> roles = rs.stream().map(RecruitsOrders::role).toList();
        apply(rs, FormationPlanner.line(roles, p.getX(), p.getZ(), p.getYRot()));
    }

    private void rally(ServerPlayer p, List<AbstractRecruitEntity> rs) {
        List<Role> roles = rs.stream().map(RecruitsOrders::role).toList();
        apply(rs, FormationPlanner.ring(roles, p.getX(), p.getZ(), 3, false));
    }

    private void apply(List<AbstractRecruitEntity> rs, List<Slot> slots) {
        for (Slot s : slots) {
            AbstractRecruitEntity r = rs.get(s.index());
            r.clearTarget();
            holdAt(r, s.x(), r.getY(), s.z(), s.facing());
        }
    }

    static void holdAt(AbstractRecruitEntity r, double x, double y, double z, float yaw) {
        double hy = y;
        if (!(r.getVehicle() != null)) {
            BlockPos surf = FormationUtils.getPositionOrSurface(r.level(), BlockPos.containing(x, y, z));
            hy = surf.getY();
        }
        r.setHoldPos(new Vec3(x, hy, z));
        r.setFollowState(3);
        r.isInFormation = true;
        r.holdFormation = true;
        r.ownerRot = yaw;
        r.rotateTicks = 40;
    }

    private void charge(ServerPlayer p, List<AbstractRecruitEntity> rs) {
        List<LivingEntity> targets = hostilesAhead(p, p.position(), CHARGE_RANGE, true);
        int i = 0;
        for (AbstractRecruitEntity r : rs) {
            r.isInFormation = false;
            r.holdFormation = false;
            r.setAggroState(1);
            r.setShouldRanged(true);
            if (!targets.isEmpty()) {
                List<LivingEntity> ok = targets.stream().filter(r::canAttack).toList();
                if (!ok.isEmpty()) {
                    LivingEntity t = ok.get(i++ % ok.size());
                    r.setTarget(t);
                    r.setHoldPos(t.position());
                    r.setFollowState(3);
                    continue;
                }
            }
            r.setFollowState(0); // free: Recruits' aggressive AI picks its own fights
        }
    }

    /** Hostiles within range; {@code cone}: only those in front of the blower (100 degree cone), the looked-at mob first. */
    static List<LivingEntity> hostilesAhead(ServerPlayer p, Vec3 from, double range, boolean cone) {
        List<LivingEntity> out = new ArrayList<>(p.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, from).inflate(range),
                e -> e.isAlive() && (e instanceof Enemy || (e instanceof Mob m && m.getTarget() == p))
                        && (!cone || Hearing.inCone(p.getYRot(), e.getX() - p.getX(), e.getZ() - p.getZ(), CONE_HALF))));
        out.sort((a, b) -> Double.compare(a.distanceToSqr(from), b.distanceToSqr(from)));
        LivingEntity looked = lookedAt(p, range);
        if (looked != null) { out.remove(looked); out.add(0, looked); }
        return out;
    }

    static LivingEntity lookedAt(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(range));
        var blockHit = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 stop = blockHit.getLocation();
        EntityHitResult hit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(p.level(), p, eye, stop,
                new AABB(eye, stop).inflate(1), e -> e instanceof LivingEntity && !(e instanceof AbstractRecruitEntity) && e != p, 0.3f);
        return hit != null && hit.getEntity() instanceof LivingEntity le ? le : null;
    }

    // ------------------------------------------------------------------ volley

    private void volley(ServerPlayer p, List<AbstractRecruitEntity> rs) {
        List<LivingEntity> targets = hostilesAhead(p, p.position(), VOLLEY_RANGE, true);
        List<UUID> shooters = new ArrayList<>(), tg = new ArrayList<>();
        int i = 0;
        for (AbstractRecruitEntity r : rs) {
            r.isInFormation = false;
            if (role(r) != Role.RANGED) {           // melee: hold and raise shields
                r.setFollowState(2);
                r.setShouldBlock(true);
                continue;
            }
            r.clearTarget();
            r.setFollowState(2);
            if (targets.isEmpty()) continue;
            List<LivingEntity> ok = targets.stream().filter(r::canAttack).toList();
            if (ok.isEmpty()) continue;
            LivingEntity t = ok.get(i++ % ok.size());
            r.getLookControl().setLookAt(t, 30, 30);
            shooters.add(r.getUUID());
            tg.add(t.getUUID());
        }
        if (!shooters.isEmpty()) pending.add(new Volley(p.serverLevel(), p.serverLevel().getGameTime() + VOLLEY_PRESENT_TICKS, shooters, tg));
        HornService.logVolley(p, shooters.size(), targets.size());
    }

    public List<String> debug(ServerPlayer owner) {
        List<String> out = new ArrayList<>();
        for (AbstractRecruitEntity r : owner.serverLevel().getEntitiesOfClass(AbstractRecruitEntity.class, owner.getBoundingBox().inflate(128),
                x -> owner.getUUID().equals(x.getOwnerUUID()))) {
            Vec3 hp = r.getHoldPos();
            out.add(String.format("recruit %s role=%s pos=%.1f %.1f %.1f hold=%s follow=%d aggro=%d vehicle=%s target=%s main=%s",
                    r.getType().toShortString(), role(r), r.getX(), r.getY(), r.getZ(),
                    hp == null ? "-" : String.format("%.1f %.1f %.1f", hp.x, hp.y, hp.z), r.getFollowState(), r.getState(),
                    r.getVehicle() == null ? "-" : r.getVehicle().getType().toShortString(),
                    r.getTarget() == null ? "-" : r.getTarget().getType().toShortString(),
                    net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(r.getMainHandItem().getItem())));
        }
        out.add("recruits owned: " + (out.size()));
        return out;
    }

    public void tick(MinecraftServer server) {
        if (pending.isEmpty()) return;
        for (Iterator<Volley> it = pending.iterator(); it.hasNext(); ) {
            Volley v = it.next();
            if (v.level().getGameTime() < v.fireAt()) {
                // keep them aimed while presenting
                for (int k = 0; k < v.shooters().size(); k++) {
                    if (v.level().getEntity(v.shooters().get(k)) instanceof AbstractRecruitEntity r
                            && v.level().getEntity(v.targets().get(k)) instanceof LivingEntity t) r.getLookControl().setLookAt(t, 30, 30);
                }
                continue;
            }
            it.remove();
            int fired = 0;
            for (int k = 0; k < v.shooters().size(); k++) {
                if (v.level().getEntity(v.shooters().get(k)) instanceof AbstractRecruitEntity r
                        && v.level().getEntity(v.targets().get(k)) instanceof LivingEntity t && t.isAlive() && r.isAlive()) {
                    if (fire(r, t)) fired++;
                }
            }
            io.github.connerkward.recruitswarhorns.RecruitsWarHornsMod.LOG.info("[recruitswarhorns] volley: {} of {} fired in tick {}", fired, v.shooters().size(), v.level().getGameTime());
        }
    }

    /** One shot through Recruits' own shot code. Unloaded guns load from a cartridge first ("make ready"); no ammo, no shot. */
    static boolean fire(AbstractRecruitEntity r, LivingEntity t) {
        r.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, t.getEyePosition());
        ItemStack main = r.getMainHandItem();
        boolean needArrows = RecruitsServerConfig.RangedRecruitsNeedArrowsToShoot.get();
        if (r instanceof BowmanEntity b && main.getItem() instanceof BowItem) {
            if (needArrows && !hasItem(r, s -> s.is(ItemTags.ARROWS))) return false;
            b.performRangedAttack(t, 1.0f);
            return true;
        }
        IWeapon w = weaponFor(main);
        if (w == null) return false;
        if (w.isGun()) {
            if (!w.isLoaded(main)) {
                if (!takeOne(r, s -> s.getDescriptionId().equals("item.musketmod.cartridge"))) return false;
                w.setLoaded(main, true);
            }
            w.performRangedAttackIWeapon(r, t.getX(), t.getY() + t.getEyeHeight() * 0.6, t.getZ(), w.getProjectileSpeed());
            w.setLoaded(main, false);
            return true;
        }
        if (main.getItem() instanceof CrossbowItem) {
            boolean charged = !main.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY).isEmpty();
            if (!charged && needArrows && !hasItem(r, s -> s.is(ItemTags.ARROWS))) return false;
            w.performRangedAttackIWeapon(r, t.getX(), t.getY() + t.getEyeHeight(), t.getZ(), w.getProjectileSpeed());
            main.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
            return true;
        }
        return false;
    }

    static IWeapon weaponFor(ItemStack s) {
        if (s.getItem() instanceof CrossbowItem) return new CrossbowWeapon();
        return switch (s.getDescriptionId()) {
            case "item.musketmod.musket" -> new MusketWeapon();
            case "item.musketmod.musket_with_bayonet" -> new MusketBayonetWeapon();
            case "item.musketmod.musket_with_scope" -> new MusketScopeWeapon();
            case "item.musketmod.blunderbuss" -> new BlunderbussWeapon();
            case "item.musketmod.pistol" -> new PistolWeapon();
            default -> null;
        };
    }

    static boolean hasItem(AbstractRecruitEntity r, java.util.function.Predicate<ItemStack> f) {
        var inv = r.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) { ItemStack s = inv.getItem(i); if (!s.isEmpty() && f.test(s)) return true; }
        return false;
    }

    static boolean takeOne(AbstractRecruitEntity r, java.util.function.Predicate<ItemStack> f) {
        var inv = r.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) { ItemStack s = inv.getItem(i); if (!s.isEmpty() && f.test(s)) { s.shrink(1); inv.setChanged(); return true; } }
        return false;
    }
}
