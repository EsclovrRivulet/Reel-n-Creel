package io.github.esclovrrivulet.creel.fishing;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.github.esclovrrivulet.creel.CreelMod;
import io.github.esclovrrivulet.creel.entity.FishEntity;
import io.github.esclovrrivulet.creel.habitat.Habitat;
import io.github.esclovrrivulet.creel.fish.Size;
import io.github.esclovrrivulet.creel.fish.Sizes;
import io.github.esclovrrivulet.creel.fish.Species;
import io.github.esclovrrivulet.creel.fish.Tier;
import io.github.esclovrrivulet.creel.habitat.Water;
import io.github.esclovrrivulet.creel.mixin.FishingHookAccessor;
import io.github.esclovrrivulet.creel.mixin.MobAccessor;

import java.lang.reflect.Field;
import io.github.esclovrrivulet.creel.compat.Compat;

public class CastingHook extends FishingHook {
    private static final Logger LOG = LoggerFactory.getLogger("creel");

    public static final int SHAKE_FREE_TICKS = 60;
    public static final double LAND_DISTANCE = 2.5, LAND_AT_BANK = 4.0;
    public static final double LINE_LENGTH_SQR = 32 * 32;

    public enum Line {
        WAITING,
        BITE,
        REST,
        PULL,
        RUN,
        ON_LINE
    }

    private Line line = Line.WAITING;
    private FightCore core;
    private FightCore lastCore;
    private boolean fought;
    public static int beatenSplashes;
    private double holdDistance;
    private int lastClick = -1000, lastClickGap, clicks;
    private int lastReel = -100;
    private Vec3 heading = Vec3.ZERO;
    private int bankSide = 1;
    private boolean atEnd;
    private AbstractFish snappedOff;
    public static int snapSounds;
    private AbstractFish fish;
    private Tier fishClass;
    private final String rod;
    private boolean fishWasKept;
    private int lineTicks, reelTicks;
    private int timeUntilLured, timeUntilHooked;
    private float fishAngle;
    private Habitat.Reading reading;
    private AbstractFish landed;

    private int lastWound = -100;
    private boolean windBlocked;

    public CastingHook(Player player, Level level, int luck, int lureSpeed, String rod, double power) {
        super(player, level, luck, lureSpeed);
        this.rod = rod;
        FishingData.RodData d = FishingData.rod(rod);
        this.setDeltaMovement(this.getDeltaMovement().scale((d != null ? d.cast() : 1.0) * power));
    }

    public boolean winding() {
        return this.tickCount - this.lastWound <= 1;
    }

    public boolean wind(Player player) {
        if (this.fish != null || this.isRemoved()) {
            return this.fish != null;
        }
        Vec3 d = player.position().subtract(this.position()).multiply(1, 0, 1);
        double h = d.length();
        if (h <= LAND_DISTANCE || (h <= LAND_AT_BANK && this.windBlocked)) {
            this.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.NEUTRAL,
                1.0F, 0.4F / (this.random.nextFloat() * 0.4F + 0.8F));
            this.discard();
            return false;
        }
        this.lastWound = this.tickCount;
        double step = Math.min(FishingData.handling().windSpeed(), h - LAND_DISTANCE + 0.01);
        Vec3 before = this.position();
        this.move(MoverType.SELF, d.scale(step / h));
        this.windBlocked = this.position().subtract(before).horizontalDistance() < step * 0.5;
        if (this.reelTicks++ % 5 == 0) {
            this.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.CROSSBOW_LOADING_MIDDLE, SoundSource.PLAYERS,
                0.35F, 1.5F + this.random.nextFloat() * 0.2F);
        }
        return true;
    }

    public void primeBite(BlockPos pos) {
        if (this.level() instanceof ServerLevel level) {
            Habitat.Reading r = Habitat.read(level, pos);
            this.reading = Conjure.anyBites(r, this.rodData()) ? r : null;
            this.timeUntilLured = 0;
            this.timeUntilHooked = 2;
            this.fishAngle = 0;
        }
    }

    public String rod() {
        return this.rod;
    }

    private FishingData.RodData rodData() {
        return FishingData.rod(this.rod);
    }

    public InteractionHand rodHand(Player player) {
        if (player.getMainHandItem().getItem() instanceof CastingRodItem r && r.rod().id().equals(this.rod)) {
            return InteractionHand.MAIN_HAND;
        }
        if (player.getOffhandItem().getItem() instanceof CastingRodItem r && r.rod().id().equals(this.rod)) {
            return InteractionHand.OFF_HAND;
        }
        return null;
    }

    public Line line() {
        return this.line;
    }

    public AbstractFish fish() {
        return this.fish;
    }

    public Tier fishClass() {
        return this.fishClass;
    }

    public AbstractFish landed() {
        return this.landed;
    }

    public double stamina() {
        return this.core == null ? 0 : this.core.stamina();
    }

    public int runs() {
        FightCore c = this.core != null ? this.core : this.lastCore;
        return c == null ? 0 : c.runs();
    }

    public FightCore core() {
        return this.core != null ? this.core : this.lastCore;
    }

    public boolean atEnd() {
        return this.atEnd;
    }

    public AbstractFish snappedOff() {
        return this.snappedOff;
    }

    public int clicks() {
        return this.clicks;
    }

    public int lastClickGap() {
        return this.lastClickGap;
    }

    public int strain() {
        return this.core == null ? 0 : this.core.strain();
    }

    public boolean holdState(Line state) {
        if (this.fish == null || this.core == null || (state != Line.REST && state != Line.PULL && state != Line.RUN)) {
            return false;
        }
        this.fought = true;
        this.core.hold(state);
        this.line = state;
        if (state == Line.RUN) {
            Player owner = this.getPlayerOwner();
            Vec3 away = owner == null ? new Vec3(1, 0, 0) : this.fish.position().subtract(owner.position()).multiply(1, 0, 1);
            this.heading = away.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : away.normalize();
        }
        if (state == Line.REST) {
            Player owner = this.getPlayerOwner();
            this.holdDistance = owner == null ? 0 : flatDistance(this.fish, owner);
        }
        this.syncFight();
        return true;
    }

    public int bendLevel() {
        if (this.fish == null) {
            return HookLevel.NONE;
        }
        return switch (this.line) {
            case WAITING -> HookLevel.NONE;
            case PULL -> HookLevel.TENSION;
            case RUN -> HookLevel.DANGER;
            default -> HookLevel.CALM;
        };
    }

    public int stage() {
        return HookLevel.stage(this.bendLevel(), this.reeling());
    }

    public boolean easing() {
        return this.core != null && this.core.easing();
    }

    public boolean reeling() {
        return this.tickCount - this.lastReel <= 1;
    }

    int luck() {
        return this.vanilla().creel$luck();
    }

    private FishingHookAccessor vanilla() {
        return (FishingHookAccessor) this;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return false;
    }

    public boolean stopFishing(Player player) {
        if (Compat.canInteractWithLevel(player) && this.rodHand(player) != null && this.distanceToSqr(player) <= LINE_LENGTH_SQR) {
            return false;
        }
        this.discard();
        return true;
    }

    public void waitForBite(BlockPos pos) {
        if (this.line != Line.WAITING || !(this.level() instanceof ServerLevel level) || this.winding()) {
            return;
        }
        int rate = 1;
        BlockPos above = pos.above();
        if (this.random.nextFloat() < 0.25F && level.isRainingAt(above)) {
            rate++;
        }
        if (this.random.nextFloat() < 0.5F && !level.canSeeSky(above)) {
            rate--;
        }
        if (this.timeUntilHooked > 0) {
            this.timeUntilHooked -= rate;
            if (this.timeUntilHooked > 0) {
                this.wake(level);
            } else {
                this.bite(level, this.reading);
            }
        } else if (this.timeUntilLured > 0) {
            this.timeUntilLured -= rate;
            if (this.reading != null) {
                this.stir(level);
            }
            if (this.timeUntilLured <= 0) {
                if (this.reading == null) {
                    this.timeUntilLured = 0;
                } else {
                    this.fishAngle = Mth.nextFloat(this.random, 0.0F, 360.0F);
                    this.timeUntilHooked = Mth.nextInt(this.random, 20, 80);
                }
            }
        } else {
            this.timeUntilLured = Mth.nextInt(this.random, 100, 600) - this.vanilla().creel$lureSpeed();
            Habitat.Reading r = Habitat.read(level, pos);
            this.reading = Conjure.anyBites(r, this.rodData()) ? r : null;
        }
    }

    private void stir(ServerLevel level) {
        float chance = 0.15F;
        if (this.timeUntilLured < 20) {
            chance += (20 - this.timeUntilLured) * 0.05F;
        } else if (this.timeUntilLured < 40) {
            chance += (40 - this.timeUntilLured) * 0.02F;
        } else if (this.timeUntilLured < 60) {
            chance += (60 - this.timeUntilLured) * 0.01F;
        }
        if (this.random.nextFloat() < chance) {
            float a = Mth.nextFloat(this.random, 0.0F, 360.0F) * Mth.DEG_TO_RAD;
            float d = Mth.nextFloat(this.random, 25.0F, 60.0F);
            double x = this.getX() + Mth.sin(a) * d * 0.1, y = Mth.floor(this.getY()) + 1.0, z = this.getZ() + Mth.cos(a) * d * 0.1;
            if (level.getBlockState(BlockPos.containing(x, y - 1.0, z)).is(Blocks.WATER)) {
                level.sendParticles(ParticleTypes.SPLASH, x, y, z, 2 + this.random.nextInt(2), 0.1, 0.0, 0.1, 0.0);
            }
        }
    }

    private void wake(ServerLevel level) {
        this.fishAngle += (float) this.random.triangle(0.0, 9.188);
        float a = this.fishAngle * Mth.DEG_TO_RAD, sin = Mth.sin(a), cos = Mth.cos(a);
        double x = this.getX() + sin * this.timeUntilHooked * 0.1F, y = Mth.floor(this.getY()) + 1.0, z = this.getZ() + cos * this.timeUntilHooked * 0.1F;
        if (level.getBlockState(BlockPos.containing(x, y - 1.0, z)).is(Blocks.WATER)) {
            if (this.random.nextFloat() < 0.15F) {
                level.sendParticles(ParticleTypes.BUBBLE, x, y - 0.1, z, 1, sin, 0.1, cos, 0.0);
            }
            float sx = sin * 0.04F, cz = cos * 0.04F;
            level.sendParticles(ParticleTypes.FISHING, x, y, z, 0, cz, 0.01, -sx, 1.0);
            level.sendParticles(ParticleTypes.FISHING, x, y, z, 0, -cz, 0.01, sx, 1.0);
        }
    }

    public boolean forceBite() {
        if (!(this.level() instanceof ServerLevel level) || this.line != Line.WAITING) {
            return false;
        }
        Habitat.Reading r = Habitat.read(level, this.blockPosition());
        return Conjure.anyBites(r, this.rodData()) && this.bite(level, r);
    }

    public boolean forceBite(Species species, Size size) {
        if (!(this.level() instanceof ServerLevel level) || this.line != Line.WAITING) {
            return false;
        }
        Conjure.Catch c = new Conjure.Catch(species, CreelMod.FISH.get(species.id()), species.tier());
        if (!this.bite(level, c)) {
            return false;
        }
        if (this.fish instanceof FishEntity f) {
            f.setSize(size, Sizes.scale(size), true);
        }
        return true;
    }

    public boolean forceBite(EntityType<? extends AbstractFish> type, Tier tier) {
        if (!(this.level() instanceof ServerLevel level) || this.line != Line.WAITING) {
            return false;
        }
        return this.bite(level, new Conjure.Catch(null, type, tier));
    }

    private boolean bite(ServerLevel level, Habitat.Reading r) {
        return this.bite(level, r == null ? null : Conjure.pick(r, this.rodData(), this.vanilla().creel$luck(), this.random));
    }

    private boolean bite(ServerLevel level, Conjure.Catch c) {
        this.timeUntilHooked = 0;
        this.timeUntilLured = 0;
        AbstractFish f = c == null ? null : this.make(level, c);
        if (f == null) {
            return false;
        }
        this.playSound(SoundEvents.FISHING_BOBBER_SPLASH, 0.25F, 1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.4F);
        double y = this.getY() + 0.5;
        int n = (int) (1.0F + this.getBbWidth() * 20.0F);
        level.sendParticles(ParticleTypes.BUBBLE, this.getX(), y, this.getZ(), n, this.getBbWidth(), 0.0, this.getBbWidth(), 0.2);
        level.sendParticles(ParticleTypes.FISHING, this.getX(), y, this.getZ(), n, this.getBbWidth(), 0.0, this.getBbWidth(), 0.2);
        this.fish = f;
        this.fishClass = c.tier();
        this.fishWasKept = f.isPersistenceRequired();
        ((MobAccessor) f).creel$setPersistenceRequired(true);
        this.vanilla().creel$setHookedEntity(f);
        this.line = Line.BITE;
        this.core = new FightCore(this.random, c.tier());
        this.lineTicks = 0;
        return true;
    }

    private AbstractFish make(ServerLevel level, Conjure.Catch c) {
        Water.Column col = Water.column(level, this.blockPosition());
        if (col == null) {
            return null;
        }
        AbstractFish f = Compat.create(c.type(), level, EntitySpawnReason.NATURAL);
        if (f == null) {
            return null;
        }
        double x = this.getX(), z = this.getZ();
        f.snapTo(x, col.floor(), z, this.random.nextFloat() * 360.0F, 0.0F);
        f.finalizeSpawn(level, level.getCurrentDifficultyAt(this.blockPosition()), EntitySpawnReason.NATURAL, null);
        for (double y = Math.max(col.floor(), col.surface() + 0.9 - f.getBbHeight()); y >= col.floor(); y -= 1.0) {
            f.setPos(x, y, z);
            if (Water.isWater(level, BlockPos.containing(x, y, z)) && level.noCollision(f)) {
                level.addFreshEntity(f);
                return f;
            }
        }
        f.discard();
        return null;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide() || this.isRemoved() || this.fish == null) {
            return;
        }
        if (!this.fish.isAlive() || this.getHookedIn() != this.fish) {
            this.letGo();
            return;
        }
        this.lineTicks++;
        if (this.fish instanceof io.github.esclovrrivulet.creel.entity.FishEntity fe) {
            fe.markOnLine();
        }
        if (this.line == Line.BITE && this.lineTicks > SHAKE_FREE_TICKS) {
            this.shakeFree();
            return;
        }
        FishingData.Fight cfg = FishingData.fight();
        if (this.line == Line.RUN || this.line == Line.PULL || this.line == Line.REST) {
            this.fight(cfg);
        }
        if (!this.isRemoved()) {
            this.syncFight();
        }
    }

    private void beginFight() {
        FishingData.Fight cfg = FishingData.fight();
        Size size = this.fish instanceof FishEntity fe ? fe.size() : Size.ORDINARY;
        this.core.begin(cfg, cfg.stamina(this.fishClass, size));
        this.fought = this.core.fighting();
        this.line = this.core.line();
        Player owner = this.getPlayerOwner();
        if (owner != null) {
            this.holdDistance = flatDistance(this.fish, owner);
        }
    }

    private void runBegins() {
        Player owner = this.getPlayerOwner();
        Vec3 away = owner == null ? Vec3.ZERO : this.fish.position().subtract(owner.position()).multiply(1, 0, 1);
        if (away.lengthSqr() < 1.0E-4) {
            float a = this.random.nextFloat() * Mth.TWO_PI;
            away = new Vec3(Mth.cos(a), 0, Mth.sin(a));
        }
        this.heading = away.normalize().yRot((this.random.nextFloat() - 0.5F) * 0.8F);
        this.bankSide = this.random.nextBoolean() ? 1 : -1;
        if (this.nearTop(this.fish)) {
            this.level().playSound(null, this.fish.getX(), this.fish.getY(), this.fish.getZ(), SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL,
                0.35F, 0.9F + this.random.nextFloat() * 0.3F);
        }
    }

    private void beaten() {
        this.line = Line.ON_LINE;
        this.atEnd = false;
        beatenSplashes++;
        if (this.level() instanceof ServerLevel level) {
            AbstractFish f = this.fish;
            int top = Water.surface(level, f.blockPosition());
            double y = top != Water.NO_SURFACE ? top + 1.0 : f.getY() + f.getBbHeight();
            double w = Math.max(0.3, f.getBbWidth() * 0.6);
            level.sendParticles(ParticleTypes.SPLASH, f.getX(), y, f.getZ(), 14, w, 0.0, w, 0.0);
            level.sendParticles(ParticleTypes.BUBBLE, f.getX(), y - 0.3, f.getZ(), 6, w * 0.5, 0.1, w * 0.5, 0.05);
            level.playSound(null, f.getX(), y, f.getZ(), SoundEvents.GENERIC_SPLASH, SoundSource.NEUTRAL, 0.6F, 0.9F + this.random.nextFloat() * 0.2F);
        }
    }

    private boolean nearTop(AbstractFish f) {
        return !Water.isWater(this.level(), BlockPos.containing(f.getX(), f.getY() + f.getBbHeight() + 1.0, f.getZ()));
    }

    private static double lineOut(AbstractFish f, Player owner) {
        return new Vec3(f.getX(), f.getY(0.8), f.getZ()).distanceTo(owner.position());
    }

    private static double flatDistance(AbstractFish f, Player owner) {
        return f.position().subtract(owner.position()).horizontalDistance();
    }

    private static float yawAlong(double x, double z) {
        return (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90.0F;
    }

    private static void pushAway(AbstractFish f, Player owner) {
        Vec3 away = f.position().subtract(owner.position()).multiply(1, 0, 1);
        if (away.lengthSqr() > 1.0E-4) {
            f.setDeltaMovement(f.getDeltaMovement().add(away.normalize().scale(0.3)));
        }
    }

    private static void faceAway(AbstractFish f, Player owner) {
        Vec3 d = f.position().subtract(owner.position());
        if (d.horizontalDistanceSqr() < 1.0E-6) {
            return;
        }
        float yaw = yawAlong(d.x, d.z);
        f.setYRot(yaw);
        f.setYBodyRot(yaw);
        f.setYHeadRot(yaw);
    }

    private void fight(FishingData.Fight cfg) {
        Player owner = this.getPlayerOwner();
        if (owner == null) {
            return;
        }
        boolean reeling = this.reeling();
        AbstractFish f = this.fish;
        switch (this.line) {
            case RUN -> this.runTick(f, owner, cfg, reeling);
            case PULL -> this.pullTick(f, owner, reeling);
            default -> this.restTick(f, owner, cfg, reeling);
        }
        Line was = this.line;
        int ev = this.core.tick(cfg, reeling);
        if (ev == FightCore.SNAP) {
            this.snap(owner, cfg);
            return;
        }
        this.line = this.core.line();
        if (this.line != Line.RUN) {
            this.atEnd = false;
        }
        if (ev == FightCore.BEATEN) {
            this.beaten();
        } else if (ev == FightCore.CHANGED && this.line != was) {
            if (this.line == Line.RUN) {
                this.runBegins();
            } else if (this.line == Line.REST) {
                this.holdDistance = flatDistance(f, owner);
            }
        }
    }

    private void runTick(AbstractFish f, Player owner, FishingData.Fight cfg, boolean reeling) {
        this.atEnd = lineOut(f, owner) >= cfg.endOfLine() - (this.atEnd ? 1.0 : 0.0);
        if (!reeling) {
            this.runOn(f, owner, cfg);
        } else {
            f.getNavigation().stop();
            faceAway(f, owner);
        }
        this.cue(f);
    }

    private void pullTick(AbstractFish f, Player owner, boolean reeling) {
        f.getNavigation().stop();
        faceAway(f, owner);
        if (!reeling) {
            f.setDeltaMovement(0, f.getDeltaMovement().y, 0);
        }
        this.tug(f);
    }

    private void restTick(AbstractFish f, Player owner, FishingData.Fight cfg, boolean reeling) {
        double h = flatDistance(f, owner);
        if (reeling) {
            this.holdDistance = h;
        } else {
            f.getNavigation().stop();
            Vec3 v = f.getDeltaMovement().scale(cfg.restDrag());
            if (h > this.holdDistance + 0.1 && h > 1.0E-4) {
                Vec3 back = owner.position().subtract(f.position()).multiply(1, 0, 1).normalize().scale(Math.min(0.1, h - this.holdDistance));
                v = new Vec3(back.x, v.y, back.z);
            }
            f.setDeltaMovement(v);
            this.holdDistance = Math.min(this.holdDistance, h);
        }
    }

    private void tug(AbstractFish f) {
        if (!(this.level() instanceof ServerLevel level) || this.tickCount % 6 != 0 || !this.nearTop(f)) {
            return;
        }
        int top = Water.surface(level, f.blockPosition());
        double y = top != Water.NO_SURFACE ? top + 1.0 : Mth.floor(f.getY() + f.getBbHeight()) + 1.0;
        double w = f.getBbWidth() * 0.3;
        level.sendParticles(ParticleTypes.FISHING, f.getX(), y, f.getZ(), 2, w, 0.0, w, 0.0);
    }

    private void runOn(AbstractFish f, Player owner, FishingData.Fight cfg) {
        Vec3 dir = this.heading;
        f.getNavigation().stop();
        if (this.atEnd) {
            f.setDeltaMovement(0, 0, 0);
            return;
        }
        if (!this.openAhead(f, dir)) {
            Vec3 side = new Vec3(-dir.z * this.bankSide, 0, dir.x * this.bankSide);
            if (this.openAhead(f, side)) {
                dir = side;
            } else if (this.openAhead(f, side.scale(-1))) {
                this.bankSide = -this.bankSide;
                dir = side.scale(-1);
            } else {
                f.setDeltaMovement(0, 0, 0);
                return;
            }
        }
        double s = cfg.runSpeed(this.fishClass) * this.core.runShare(cfg);
        f.setDeltaMovement(dir.x * s, 0, dir.z * s);
        float yaw = yawAlong(dir.x, dir.z);
        f.setYRot(yaw);
        f.setYBodyRot(yaw);
        f.setYHeadRot(yaw);
    }

    private boolean openAhead(AbstractFish f, Vec3 dir) {
        double reach = f.getBbWidth() * 0.5 + 0.6;
        return Water.isWater(this.level(), BlockPos.containing(f.getX() + dir.x * reach, f.getY() + f.getBbHeight() * 0.5, f.getZ() + dir.z * reach));
    }

    private void cue(AbstractFish f) {
        if (!(this.level() instanceof ServerLevel level) || (this.tickCount & 1) != 0 || !this.nearTop(f)) {
            return;
        }
        double y = Mth.floor(f.getY() + f.getBbHeight()) + 1.0;
        int top = Water.surface(level, f.blockPosition());
        if (top != Water.NO_SURFACE) {
            y = top + 1.0;
        }
        double w = f.getBbWidth() * 0.5;
        level.sendParticles(ParticleTypes.SPLASH, f.getX(), y, f.getZ(), 3, w, 0.0, w, 0.0);
        level.sendParticles(ParticleTypes.FISHING, f.getX(), y, f.getZ(), 2, w, 0.0, w, 0.0);
        if (this.tickCount % 8 == 0) {
            level.playSound(null, f.getX(), y, f.getZ(), this.random.nextBoolean() ? SoundEvents.FISH_SWIM : SoundEvents.GENERIC_SPLASH,
                SoundSource.NEUTRAL, 0.3F, 0.9F + this.random.nextFloat() * 0.3F);
        }
    }

    private void snap(Player owner, FishingData.Fight cfg) {
        AbstractFish f = this.fish;
        this.letGo();
        pushAway(f, owner);
        this.level().playSound(null, owner.getX(), owner.getEyeY(), owner.getZ(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.8F,
            0.8F + this.random.nextFloat() * 0.4F);
        snapSounds++;
        InteractionHand hand = this.rodHand(owner);
        if (hand != null && cfg.snapDamage() > 0) {
            Compat.hurtAndBreak(owner.getItemInHand(hand), cfg.snapDamage(), owner, hand);
        }
        this.snappedOff = f;
        this.discard();
    }

    private void syncFight() {
        int value = this.bendLevel();
        if (((HookLevel) this).creel$fishLevel() != value) {
            ((HookLevel) this).creel$setFishLevel(value);
        }
    }

    private void letGo() {
        if (this.fish != null && this.fish.isAlive()) {
            ((MobAccessor) this.fish).creel$setPersistenceRequired(this.fishWasKept);
        }
        this.fish = null;
        this.fishClass = null;
        this.line = Line.WAITING;
        this.lastCore = this.core != null ? this.core : this.lastCore;
        this.core = null;
        this.atEnd = false;
        this.fought = false;
        this.syncFight();
        this.reading = null;
        this.timeUntilLured = 0;
        this.timeUntilHooked = 0;
        if (this.getHookedIn() != null) {
            this.vanilla().creel$setHookedEntity(null);
        }
    }

    private void shakeFree() {
        AbstractFish f = this.fish;
        this.letGo();
        Player owner = this.getPlayerOwner();
        if (owner != null) {
            pushAway(f, owner);
        }
        this.playSound(SoundEvents.FISHING_BOBBER_SPLASH, 0.15F, 0.7F);
    }

    public boolean reel(Player player) {
        if (this.fish == null || this.line == Line.WAITING) {
            return false;
        }
        this.lastReel = this.tickCount;
        if (this.line == Line.BITE) {
            this.beginFight();
        }
        AbstractFish f = this.fish;
        Vec3 d = player.position().subtract(f.position());
        double h = d.horizontalDistance();
        boolean nearTop = this.nearTop(f);
        boolean near = h <= LAND_DISTANCE || (h <= LAND_AT_BANK && f.horizontalCollision);
        FishingData.Fight cfg = FishingData.fight();
        boolean tiredRest = this.line == Line.REST && this.core.staminaShare() <= cfg.landBelow();
        if (near && nearTop && (this.line == Line.ON_LINE || tiredRest)) {
            this.land(player);
            return false;
        }
        if (near && this.line == Line.REST && !tiredRest) {
            this.core.spook(cfg);
            this.line = this.core.line();
        }
        boolean fighting = this.line == Line.RUN || this.line == Line.PULL;
        double gain = switch (this.line) {
            case RUN -> cfg.runReelGain();
            case PULL -> cfg.pullReelGain();
            case ON_LINE -> this.fought ? cfg.beatenReelGain() : 1.0;
            default -> 1.0;
        };
        double reelSpeed = FishingData.reelSpeed(this.fishClass);
        double speed;
        if (this.line == Line.ON_LINE) {
            speed = reelSpeed * gain;
        } else {
            speed = near ? 0 : FightCore.pacedReel(cfg, reelSpeed, h - LAND_DISTANCE, this.core.stamina()) * gain;
        }
        double vy = Water.isWater(this.level(), BlockPos.containing(f.getX(), f.getY() + f.getBbHeight() + 0.2, f.getZ())) ? 0.06 : 0.0;
        f.setDeltaMovement(d.x / h * speed, vy, d.z / h * speed);
        float yaw = yawAlong(d.x, d.z) + (fighting ? 180.0F : 0.0F);
        f.setYRot(yaw);
        f.setYBodyRot(yaw);
        if (this.reelTicks++ % 5 == 0) {
            this.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.CROSSBOW_LOADING_MIDDLE, SoundSource.PLAYERS,
                0.35F, 1.5F + this.random.nextFloat() * 0.2F);
        }
        this.click(player, cfg);
        return true;
    }

    private void click(Player player, FishingData.Fight cfg) {
        int gap = cfg.clickGap(this.line);
        int since = this.tickCount - this.lastClick;
        if (since < gap) {
            return;
        }
        this.lastClickGap = since;
        this.lastClick = this.tickCount;
        this.clicks++;
        float pitch = (float) cfg.clickPitch(this.line);
        this.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.NOTE_BLOCK_HAT, SoundSource.PLAYERS,
            (float) cfg.clickVolume(), pitch);
    }

    private void land(Player player) {
        AbstractFish f = this.fish;
        this.letGo();
        int top = Water.surface(this.level(), f.blockPosition());
        if (top != Water.NO_SURFACE) {
            Vec3 was = f.position();
            f.setPos(was.x, Math.max(was.y, top + 1.05), was.z);
            if (!this.level().noCollision(f)) {
                f.setPos(was.x, was.y, was.z);
            }
        }
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SPLASH, f.getX(), f.getY(), f.getZ(), 6, f.getBbWidth() * 0.5, 0.0, f.getBbWidth() * 0.5, 0.0);
        }
        InteractionHand hand = this.rodHand(player);
        boolean taken = this.level() instanceof ServerLevel level && CatchInto.take(level, player, hand, f);
        if (!taken) {
            this.fling(f, player);
        }
        this.level().playSound(null, f.getX(), f.getY(), f.getZ(), SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, 0.3F, 1.2F);
        this.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.NEUTRAL,
            1.0F, 0.4F / (this.random.nextFloat() * 0.4F + 0.8F));
        if (this.level() instanceof ServerLevel level) {
            Treasure.roll(level, this, f, player, hand != null ? player.getItemInHand(hand) : ItemStack.EMPTY);
        }
        if (hand != null) {
            Compat.hurtAndBreak(player.getItemInHand(hand), 1, player, hand);
        }
        player.awardStat(Stats.FISH_CAUGHT, 1);
        this.landed = f;
        this.discard();
    }

    private void fling(AbstractFish f, Player player) {
        Vec3 d = player.position().subtract(f.position());
        double vy = Math.sqrt(0.16 * (Math.max(0.0, d.y) + 1.0));
        double y = 0.0, v = vy, reach = 0.0, k = 1.0;
        for (int t = 0; t < 100 && (t < 2 || v > 0.0 || y > d.y); t++) {
            y += v;
            v = (v - 0.08) * 0.98;
            reach += k;
            k *= 0.91;
        }
        double s = 0.85 / reach;
        f.setDeltaMovement(d.x * s, vy, d.z * s);
        f.needsSync = true;
        if (f instanceof FishEntity fe) {
            fe.markLanded();
        }
    }

    @Override
    public int retrieve(ItemStack rod) {
        if (this.fish != null) {
            this.letGo();
            this.discard();
            return 0;
        }
        return super.retrieve(rod);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (this.fish != null) {
            this.letGo();
        }
        super.remove(reason);
    }

    public static final class State {
        private static final Field FIELD;
        private static final Object FLYING, BOBBING, HOOKED;

        static {
            Field f = null;
            Object fly = null, bob = null, hook = null;
            try {
                f = Compat.hookStateField();
                f.setAccessible(true);
                for (Object o : f.getType().getEnumConstants()) {
                    switch (((Enum<?>) o).name()) {
                        case "FLYING" -> fly = o;
                        case "BOBBING" -> bob = o;
                        case "HOOKED_IN_ENTITY" -> hook = o;
                        default -> { }
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                LOG.error("creel: cannot reach the fishing hook's state, the bobber will not ride a hooked fish", e);
                f = null;
            }
            FIELD = f;
            FLYING = fly;
            BOBBING = bob;
            HOOKED = hook;
        }

        private State() {}

        public static void afterHookedChanged(FishingHook hook, boolean hasEntity) {
            if (FIELD == null) {
                return;
            }
            try {
                Object s = FIELD.get(hook);
                if ((hasEntity && s == BOBBING) || (!hasEntity && s == HOOKED)) {
                    FIELD.set(hook, FLYING);
                }
            } catch (IllegalAccessException e) {
                LOG.error("creel: cannot set the fishing hook's state", e);
            }
        }
    }
}
