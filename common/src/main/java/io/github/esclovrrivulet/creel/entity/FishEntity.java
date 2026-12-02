package io.github.esclovrrivulet.creel.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import io.github.esclovrrivulet.creel.CreelMod;
import io.github.esclovrrivulet.creel.fish.Size;
import io.github.esclovrrivulet.creel.fish.Sizes;
import io.github.esclovrrivulet.creel.fish.Tier;
import io.github.esclovrrivulet.creel.item.FishBucketItem;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ServerLevelAccessor;
import io.github.esclovrrivulet.creel.fish.FishTable;
import io.github.esclovrrivulet.creel.fish.Species;
import io.github.esclovrrivulet.creel.habitat.FishSpawner;
import io.github.esclovrrivulet.creel.habitat.HabitatData;
import net.minecraft.world.entity.ai.goal.FollowFlockLeaderGoal;
import net.minecraft.world.entity.animal.fish.AbstractSchoolingFish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public class FishEntity extends AbstractSchoolingFish {
    private static final EntityDataAccessor<Byte> DATA_SIZE = SynchedEntityData.defineId(FishEntity.class, EntityDataSerializers.BYTE);
    private float sizeFactor = 1.0F;
    private boolean sized;

    public FishEntity(EntityType<? extends FishEntity> type, Level level) {
        super(type, level);
        this.steer = new io.github.esclovrrivulet.creel.entity.school.SteerMoveControl(this, this.moveControl);
        this.moveControl = this.steer;
    }

    private io.github.esclovrrivulet.creel.entity.school.SteerMoveControl steer;
    private final io.github.esclovrrivulet.creel.entity.school.SchoolMind mind = new io.github.esclovrrivulet.creel.entity.school.SchoolMind();

    public io.github.esclovrrivulet.creel.entity.school.SteerMoveControl steerControl() {
        return this.steer;
    }

    public io.github.esclovrrivulet.creel.entity.school.SchoolMind mind() {
        return this.mind;
    }

    public void markOnLine() {
        this.mind.markOnLine(this.level().getGameTime());
    }

    public boolean landing() {
        return this.landing;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) {
            this.swimTilt();
            return;
        }
        io.github.esclovrrivulet.creel.entity.school.Schooling.tick(this);
    }

    private void swimTilt() {
        this.pitchUpO = this.pitchUp;
        double dx = this.getX() - this.xo, dy = this.getY() - this.yo, dz = this.getZ() - this.zo;
        double run = Math.sqrt(dx * dx + dz * dz);
        float target = this.isInWater() && run + Math.abs(dy) > 0.02
            ? Mth.clamp((float) (Mth.atan2(dy, Math.max(run, 0.02)) * Mth.RAD_TO_DEG), -TILT_MAX, TILT_MAX) : 0.0F;
        this.pitchUp = Mth.approachDegrees(this.pitchUp, target, TILT_RATE);
    }

    private static final float TILT_MAX = 40.0F, TILT_RATE = 4.0F;
    private float pitchUp, pitchUpO;

    public float pitchUp(float partialTick) {
        return Mth.lerp(partialTick, this.pitchUpO, this.pitchUp);
    }

    private Species species;

    public Species species() {
        Species s = this.species;
        if (s == null) {
            s = FishTable.BY_ID.get(EntityType.getKey(this.getType()).getPath());
            this.species = s;
        }
        return s;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.removeAllGoals(goal -> goal instanceof FollowFlockLeaderGoal);
        if (this.species().schools()) {
            this.goalSelector.addGoal(5, new SameKindFlockGoal(this));
        }
        this.goalSelector.removeAllGoals(goal -> goal instanceof net.minecraft.world.entity.ai.goal.AvoidEntityGoal);
        this.goalSelector.addGoal(2, new io.github.esclovrrivulet.creel.entity.school.Schooling.PlayerAvoid(this));
        this.goalSelector.addGoal(2, new io.github.esclovrrivulet.creel.entity.school.Schooling.FleeGoal(this));
        if (io.github.esclovrrivulet.creel.entity.school.Schooling.boids(this)) {
            this.goalSelector.addGoal(3, new io.github.esclovrrivulet.creel.entity.school.Schooling.SchoolGoal(this));
        }
        if (this.species().breeds()) {
            this.goalSelector.addGoal(1, new FishMating.MatingGoal(this));
            this.followGoal = new SeagrassFollowGoal(this);
            this.goalSelector.addGoal(1, this.followGoal);
        }
    }

    private SeagrassFollowGoal followGoal;

    public boolean followsSeagrass() {
        return this.followGoal != null;
    }

    public Player followingSeagrass() {
        return this.followGoal == null ? null : this.followGoal.following();
    }

    @Override
    public int getMaxSchoolSize() {
        Species s = this.species();
        return FishSpawner.schoolMax(s, HabitatData.get(s.id()));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, SpawnGroupData data) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data);
        if (!this.sized) {
            this.rollSize();
        }
        if (!this.species().schools() && this.isFollower()) {
            this.stopFollowing();
        }
        return result;
    }

    @Override
    public void checkDespawn() {
        if (this.level().getDifficulty() == Difficulty.PEACEFUL && !this.getType().isAllowedInPeaceful()) {
            this.discard();
            return;
        }
        boolean persistent = this.isPersistenceRequired() || this.requiresCustomPersistence();
        Player player = this.level().getNearestPlayer(this, -1.0);
        if (player != null) {
            double d = player.distanceToSqr(this);
            int far = MobCategory.WATER_AMBIENT.getDespawnDistance();
            int farSq = far * far;
            if (!persistent && d > farSq && this.removeWhenFarAway(d)) {
                this.discard();
            }
            int near = this.getType().getCategory().getNoDespawnDistance();
            int nearSq = near * near;
            if (!persistent && this.noActionTime > 600 && this.random.nextInt(800) == 0 && d > nearSq && this.removeWhenFarAway(d)) {
                this.discard();
            } else if (d < nearSq) {
                this.noActionTime = 0;
            }
        }
    }

    public Size size() {
        return Size.byOrdinal(this.entityData.get(DATA_SIZE));
    }

    public float sizeFactor() {
        return this.sizeFactor;
    }

    public void setSize(Size size, float factor, boolean full) {
        this.sized = true;
        this.sizeFactor = factor;
        this.entityData.set(DATA_SIZE, (byte) size.ordinal());
        AttributeInstance scale = this.getAttribute(Attributes.SCALE);
        if (scale != null) {
            scale.setBaseValue(factor);
            this.refreshDimensions();
        }
        AttributeInstance health = this.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.setBaseValue(Sizes.health(this.species().health(), factor));
        }
        if (full) {
            this.setHealth(this.getMaxHealth());
        }
    }

    private void rollSize() {
        Sizes.Rolled r = Sizes.roll(this.species().tier(), this.getRandom());
        this.setSize(r.size(), r.factor(), true);
    }

    private boolean readSize(String key, float saved) {
        Size s = Size.byKey(key);
        if (s == null) {
            return false;
        }
        this.setSize(s, saved > 0 ? saved : Sizes.scale(s), saved <= 0);
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SIZE, (byte) Size.ORDINARY.ordinal());
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        if (this.sized) {
            out.putString("CreelSize", this.size().key);
            out.putFloat("CreelScale", this.sizeFactor);
        }
        if (this.landedAt != NO_MARK) {
            out.putLong("CreelLanded", this.landedAt);
        } else if (this.landing) {
            out.putBoolean("CreelLanding", true);
        }
        if (this.loveUntil > 0) {
            out.putLong("CreelLoveUntil", this.loveUntil);
        }
        if (this.cooldownUntil > 0) {
            out.putLong("CreelBreedCooldown", this.cooldownUntil);
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        if (!this.readSize(in.getStringOr("CreelSize", ""), in.getFloatOr("CreelScale", 0.0F)) && !this.sized && !this.level().isClientSide()) {
            this.rollSize();
        }
        this.landedAt = in.getLongOr("CreelLanded", NO_MARK);
        this.landing = in.getBooleanOr("CreelLanding", false);
        this.setLoveUntil(in.getLongOr("CreelLoveUntil", 0L));
        this.cooldownUntil = in.getLongOr("CreelBreedCooldown", 0L);
    }

    @Override
    protected Component getTypeName() {
        return this.size().name(super.getTypeName());
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(CreelMod.FISH_BUCKET);
    }

    @Override
    public void saveToBucketTag(ItemStack stack) {
        super.saveToBucketTag(stack);
        FishBucketItem.fill(stack, this.species(), this.size(), this.sizeFactor);
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        this.readSize(tag.getStringOr("CreelSize", ""), tag.getFloatOr("CreelScale", 0.0F));
        super.loadFromBucketTag(tag);
    }

    private long loveUntil, cooldownUntil;
    private FishMating.Pairing pairing;
    private long mateGate;

    public long mateGate() {
        return this.mateGate;
    }

    public FishMating.Pairing pairing() {
        return this.pairing;
    }

    void setPairing(FishMating.Pairing p) {
        this.pairing = p;
        this.mateGate = p != null ? Long.MAX_VALUE : this.loveUntil;
    }

    public boolean inLove(long now) {
        return this.loveUntil > now;
    }

    public boolean onCooldown(long now) {
        return this.cooldownUntil > now;
    }

    public long loveUntil() {
        return this.loveUntil;
    }

    public long cooldownUntil() {
        return this.cooldownUntil;
    }

    public void setLoveUntil(long until) {
        this.loveUntil = until;
        this.mateGate = this.pairing != null ? Long.MAX_VALUE : until;
    }

    public void setCooldownUntil(long until) {
        this.cooldownUntil = until;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player.getItemInHand(hand).is(Items.SEAGRASS)) {
            return FishBreeding.feed(this, player, hand);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == FishBreeding.HEARTS) {
            for (int i = 0; i < 7; i++) {
                double vx = this.random.nextGaussian() * 0.02, vy = this.random.nextGaussian() * 0.02, vz = this.random.nextGaussian() * 0.02;
                this.level().addParticle(ParticleTypes.HEART, this.getRandomX(1.0), this.getRandomY() + 0.5, this.getRandomZ(1.0), vx, vy, vz);
            }
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.COD_AMBIENT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.COD_DEATH;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.COD_HURT;
    }

    private static final long NO_MARK = Long.MIN_VALUE;
    private static final double LANDED_HOP = 0.28;
    private static final double LANDED_REACH = 0.3, LANDED_CARRY = 5.0;
    private long landedAt = NO_MARK;
    private boolean landing;

    public void markLanded() {
        this.landing = true;
        this.landedAt = NO_MARK;
    }

    public BlockPos landedBlock() {
        return this.landedAt == NO_MARK ? null : BlockPos.of(this.landedAt);
    }

    @Override
    protected void doWaterSplashEffect() {
        this.landing = false;
        this.landedAt = NO_MARK;
        super.doWaterSplashEffect();
    }

    @Override
    protected SoundEvent getFlopSound() {
        if ((this.landing || this.landedAt != NO_MARK) && !this.level().isClientSide()) {
            if (this.landedAt == NO_MARK) {
                this.landedAt = this.blockPosition().asLong();
                this.landing = false;
            }
            BlockPos at = BlockPos.of(this.landedAt);
            double vx = this.sideways(this.getX() - (at.getX() + 0.5));
            double vz = this.sideways(this.getZ() - (at.getZ() + 0.5));
            double vy = this.getDeltaMovement().y - 0.4 + LANDED_HOP;
            this.setDeltaMovement(vx, vy, vz);
            this.getNavigation().stop();
            this.setSpeed(0.0F);
            this.setZza(0.0F);
        }
        return SoundEvents.COD_FLOP;
    }

    private double sideways(double off) {
        double v = (this.random.nextFloat() * 2.0F - 1.0F) * 0.025;
        return Mth.clamp(v, (-LANDED_REACH - off) / LANDED_CARRY, (LANDED_REACH - off) / LANDED_CARRY);
    }
}
