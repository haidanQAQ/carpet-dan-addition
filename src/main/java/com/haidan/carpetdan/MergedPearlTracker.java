package com.haidan.carpetdan;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.monster.Endermite;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Server-side state for {@code mergePearl}: the merged owner lists, the per-level merge index and
 * the owner-lifecycle handling.
 *
 * <p>Only the representative pearl (the first owner in the list) is registered in a
 * {@code ServerPlayer}'s ender-pearl set, so vanilla ticket refresh keeps working on one entity.
 * Merged pearls are deliberately filtered out of playerdata saves and out of the logout removal
 * seen in {@code PlayerList.remove}: they live only in the world save, and their owner list rides
 * along in the entity NBT. Every other owner is just a UUID in the list; the pearl is teleported
 * (and damaged) once per list entry when the representative pearl hits something.</p>
 *
 * <p>The list intentionally keeps duplicates: two pearls thrown by the same player are two logical
 * pearls and are both replayed. Merge order is preserved and merged groups can merge again.</p>
 */
public final class MergedPearlTracker {
    /** NBT key for the merged owner list; only written when the list has more than one member. */
    public static final String OWNERS_TAG = "CarpetDanMergedOwners";

    private static final int FLAG_NO_GRAVITY = 1;
    private static final int FLAG_IN_WATER = 2;

    /** Owner list per merged pearl (more than one entry = merged). Weak so unloaded pearls are not pinned. */
    private static final Map<ThrownEnderpearl, List<UUID>> OWNERS = new WeakHashMap<>();

    /** Last merge-index key of a pearl, so a moved pearl can drop its old entry. */
    private static final Map<ThrownEnderpearl, PearlKey> KEYS = new WeakHashMap<>();

    /** Exact position + motion -> pearl, per level. */
    private static final Map<ServerLevel, Map<PearlKey, ThrownEnderpearl>> INDEX = new WeakHashMap<>();

    private MergedPearlTracker() {
    }

    /**
     * Exact merge key. Positions and motion are compared bit-for-bit; there is deliberately no
     * epsilon, distance or speed tolerance, so ordinary gameplay pearls almost never merge.
     */
    public record PearlKey(long x, long y, long z, long mx, long my, long mz, int flags) {
    }

    public static boolean isMerged(ThrownEnderpearl pearl) {
        List<UUID> owners = OWNERS.get(pearl);
        return owners != null && owners.size() > 1;
    }

    /** The merged owner list, or {@code null} for a normal single-owner pearl. */
    public static @Nullable List<UUID> owners(ThrownEnderpearl pearl) {
        return OWNERS.get(pearl);
    }

    /**
     * Filters merged pearls out of a player's ender pearl set. Merged pearls are stored only in the
     * world (their owner list rides along in the entity NBT), so they must never be copied into
     * playerdata and must never be removed from the world when a player logs out or the server stops.
     */
    public static Set<ThrownEnderpearl> withoutMerged(final Set<ThrownEnderpearl> pearls) {
        if (pearls.isEmpty()) {
            return pearls;
        }

        Set<ThrownEnderpearl> filtered = new LinkedHashSet<>(pearls);
        filtered.removeIf(MergedPearlTracker::isMerged);
        return filtered;
    }

    public static @Nullable UUID ownerUuid(ThrownEnderpearl pearl) {
        return ((PearlOwnerAccess) pearl).carpetdan$pearlOwnerUuid();
    }

    /**
     * Called from {@code ThrownEnderpearl.tick()} TAIL. Re-indexes the pearl and merges it with an
     * identical pearl indexed earlier this tick, if there is one.
     */
    public static void index(ThrownEnderpearl pearl) {
        if (!(pearl.level() instanceof ServerLevel level)) {
            return;
        }

        Map<PearlKey, ThrownEnderpearl> index = INDEX.computeIfAbsent(level, ignored -> new HashMap<>());
        PearlKey previousKey = KEYS.remove(pearl);
        if (previousKey != null) {
            index.remove(previousKey, pearl);
        }

        if (!CarpetDanSettings.mergePearlAllowsSpeed(pearl.getDeltaMovement().length())) {
            // Below the configured threshold, or merging disabled by -1: leave the pearl
            // unindexed so it can neither start nor join a merge.
            return;
        }

        PearlKey key = keyOf(pearl);

        ThrownEnderpearl candidate = index.get(key);
        if (candidate != null && candidate != pearl) {
            // The entry may be stale if the pearl moved without ticking (frozen in a weak-load chunk).
            if (candidate.isRemoved() || !key.equals(keyOf(candidate))) {
                index.remove(key, candidate);
                candidate = null;
            }
        }

        if (candidate == null) {
            index.put(key, pearl);
            KEYS.put(pearl, key);
            return;
        }

        merge(pearl, candidate, key, index);
    }

    private static void merge(ThrownEnderpearl pearl, ThrownEnderpearl other, PearlKey key,
                              Map<PearlKey, ThrownEnderpearl> index) {
        boolean pearlOwned = ownerUuid(pearl) != null;
        boolean otherOwned = ownerUuid(other) != null;
        // Keep an owned pearl as the representative, otherwise keep the one indexed first.
        ThrownEnderpearl keep = pearlOwned && !otherOwned ? pearl : other;
        ThrownEnderpearl drop = keep == pearl ? other : pearl;

        List<UUID> merged = new ArrayList<>(ownersOf(keep));
        merged.addAll(ownersOf(drop));
        OWNERS.put(keep, merged);
        KEYS.put(keep, key);
        index.put(key, keep);

        KEYS.remove(drop);
        OWNERS.remove(drop);
        drop.discard();
    }

    private static List<UUID> ownersOf(ThrownEnderpearl pearl) {
        List<UUID> owners = OWNERS.get(pearl);
        if (owners != null) {
            return owners;
        }
        UUID owner = ownerUuid(pearl);
        return owner == null ? List.of() : List.of(owner);
    }

    /** Called from {@code ThrownEnderpearl.onRemoval} HEAD: drop all state for a removed pearl. */
    public static void onRemoved(ThrownEnderpearl pearl) {
        OWNERS.remove(pearl);
        PearlKey key = KEYS.remove(pearl);
        if (key != null && pearl.level() instanceof ServerLevel level) {
            Map<PearlKey, ThrownEnderpearl> index = INDEX.get(level);
            if (index != null) {
                index.remove(key, pearl);
            }
        }
    }

    /** Called from {@code Projectile.readAdditionalSaveData} TAIL for a pearl loaded from disk. */
    public static void restore(ThrownEnderpearl pearl, List<UUID> saved) {
        List<UUID> owners = new ArrayList<>(saved);
        UUID representative = ownerUuid(pearl);
        if (representative == null) {
            representative = owners.isEmpty() ? null : owners.get(0);
            if (representative != null) {
                ((PearlOwnerAccess) pearl).carpetdan$setPearlOwnerUuid(representative);
            }
        }
        if (representative != null) {
            owners.remove(representative);
            owners.add(0, representative);
        }
        OWNERS.put(pearl, owners);
    }

    /**
     * Called from {@code ThrownEnderpearl.tick()} HEAD. Cheap safety net for a representative that
     * died or went offline without the event hooks firing; also re-picks an online owner so the
     * pearl keeps refreshing its loading ticket.
     */
    public static void ensureRepresentative(ThrownEnderpearl pearl) {
        List<UUID> owners = OWNERS.get(pearl);
        if (owners == null || owners.size() <= 1) {
            return;
        }

        UUID representative = ownerUuid(pearl);
        Entity entity = representative == null ? null : resolve(pearl, representative);

        if (entity == null) {
            // Representative offline: hand over to any online member so ticket refresh continues.
            UUID next = pickOnline(pearl, owners, representative);
            if (next != null) {
                setRepresentative(pearl, next, owners);
            }
            return;
        }

        if (entity instanceof ServerPlayer player
                && !player.isAlive()
                && !player.wonGame
                && pearl.level() instanceof ServerLevel serverLevel
                && serverLevel.getGameRules().get(GameRules.ENDER_PEARLS_VANISH_ON_DEATH)) {
            removeOwner(pearl, owners, player.getUUID());
        }
    }

    /** Called from {@code ServerPlayer.die} HEAD. */
    public static void onOwnerDeath(ServerPlayer player, boolean pearlsVanish) {
        if (!pearlsVanish) {
            return;
        }
        UUID uuid = player.getUUID();
        for (ThrownEnderpearl pearl : snapshot()) {
            List<UUID> owners = OWNERS.get(pearl);
            if (owners == null || !owners.contains(uuid)) {
                continue;
            }
            removeOwner(pearl, owners, uuid);
        }
    }

    /**
     * Called from {@code PlayerList.remove} HEAD. If the representative logs out, another online
     * member takes over, so the pearl never leaves the world with a departing player. Membership of
     * the departing player is kept: the pearl simply stays registered to the new representative and
     * will not be restored from the old player's data (no duplicate pearl).
     */
    public static void onOwnerLogout(ServerPlayer player) {
        UUID uuid = player.getUUID();
        for (ThrownEnderpearl pearl : snapshot()) {
            List<UUID> owners = OWNERS.get(pearl);
            if (owners == null || !owners.contains(uuid)) {
                continue;
            }
            if (!uuid.equals(ownerUuid(pearl))) {
                // Non-representative logout: membership stays, but it is not saved to player data.
                continue;
            }
            UUID next = pickOnline(pearl, owners, uuid);
            if (next != null) {
                setRepresentative(pearl, next, owners);
            }
        }
    }

    private static void removeOwner(ThrownEnderpearl pearl, List<UUID> owners, UUID uuid) {
        boolean wasRepresentative = uuid.equals(ownerUuid(pearl));
        owners.removeIf(uuid::equals);
        if (owners.isEmpty()) {
            pearl.discard();
            return;
        }
        if (wasRepresentative) {
            UUID next = pickOnline(pearl, owners, null);
            if (next == null) {
                next = owners.get(0);
            }
            setRepresentative(pearl, next, owners);
        }
    }

    private static void setRepresentative(ThrownEnderpearl pearl, UUID uuid, List<UUID> owners) {
        owners.remove(uuid);
        owners.add(0, uuid);
        ((PearlOwnerAccess) pearl).carpetdan$setPearlOwnerUuid(uuid);
    }

    private static @Nullable UUID pickOnline(ThrownEnderpearl pearl, List<UUID> owners, @Nullable UUID exclude) {
        for (UUID uuid : owners) {
            if (uuid.equals(exclude)) {
                continue;
            }
            Entity entity = resolve(pearl, uuid);
            if (entity instanceof ServerPlayer player && !player.isRemoved() && player.isAlive()) {
                return uuid;
            }
        }
        return null;
    }

    /**
     * One vanilla {@code Projectile.onHit} replay: the 0-damage entity hit and the block
     * {@code onProjectileHit} hook. Called once per merged pearl before every owner is teleported.
     */
    public static void applyProjectileHit(ThrownEnderpearl pearl, ServerLevel level, HitResult hitResult) {
        if (hitResult.getType() == HitResult.Type.ENTITY) {
            EntityHitResult entityHit = (EntityHitResult) hitResult;
            Entity hit = entityHit.getEntity();
            hit.hurt(pearl.damageSources().thrown(pearl, pearl.getOwner()), 0.0F);
            level.gameEvent(GameEvent.PROJECTILE_LAND, hitResult.getLocation(), GameEvent.Context.of(pearl, null));
        } else if (hitResult.getType() == HitResult.Type.BLOCK) {
            BlockHitResult blockHit = (BlockHitResult) hitResult;
            BlockPos pos = blockHit.getBlockPos();
            BlockState state = level.getBlockState(pos);
            state.onProjectileHit(level, state, blockHit, pearl);
            level.gameEvent(GameEvent.PROJECTILE_LAND, pos, GameEvent.Context.of(pearl, state));
        }
    }

    /** Spawns the vanilla 32 PORTAL particles; kept out of the hot path for normal pearls. */
    public static void spawnParticles(ThrownEnderpearl pearl, ServerLevel level) {
        for (int i = 0; i < 32; i++) {
            level.addParticle(
                    ParticleTypes.PORTAL,
                    pearl.getX(),
                    pearl.getY() + pearl.getRandom().nextDouble() * 2.0,
                    pearl.getZ(),
                    pearl.getRandom().nextGaussian(),
                    0.0,
                    pearl.getRandom().nextGaussian());
        }
    }

    /**
     * Replays the vanilla teleport block for every stored owner: validity check, per-pearl
     * endermite roll, portal cooldown, {@code oldPosition()} teleport, fall-distance and impulse
     * reset, one {@code hurtServer} per logical pearl, and the vanilla sound once per hit.
     */
    public static void teleportAllOwners(ThrownEnderpearl pearl, ServerLevel level, List<UUID> owners) {
        Vec3 teleportPos = pearl.oldPosition();
        boolean playedSound = false;
        for (UUID uuid : owners) {
            Entity owner = resolve(pearl, uuid);
            if (owner == null || !isAllowedToTeleportOwner(owner, level)) {
                continue;
            }
            if (owner instanceof ServerPlayer player) {
                if (!player.connection.isAcceptingMessages()) {
                    continue;
                }
                if (pearl.getRandom().nextFloat() < 0.05F
                        && level.isSpawningMonsters()
                        && level.getLevelData().getDifficulty() != Difficulty.PEACEFUL) {
                    Endermite endermite = EntityTypes.ENDERMITE.create(level, EntitySpawnReason.TRIGGERED);
                    if (endermite != null) {
                        endermite.snapTo(owner.getX(), owner.getY(), owner.getZ(), owner.getYRot(), owner.getXRot());
                        level.addFreshEntity(endermite);
                    }
                }
                if (pearl.isOnPortalCooldown()) {
                    owner.setPortalCooldown();
                }
                ServerPlayer newOwner = player.teleport(new TeleportTransition(
                        level, teleportPos, Vec3.ZERO, 0.0F, 0.0F, Relative.ROTATION, TeleportTransition.DO_NOTHING));
                if (newOwner != null) {
                    newOwner.resetFallDistance();
                    newOwner.resetCurrentImpulseContext();
                    newOwner.hurtServer(player.level(), pearl.damageSources().enderPearl(), 5.0F);
                }
                playedSound = true;
            } else {
                Entity newOwner = owner.teleport(new TeleportTransition(
                        level, teleportPos, Vec3.ZERO, owner.getYRot(), owner.getXRot(), TeleportTransition.DO_NOTHING));
                if (newOwner != null) {
                    newOwner.resetFallDistance();
                }
                if (newOwner instanceof LivingEntity living) {
                    living.resetCurrentImpulseContext();
                }
                playedSound = true;
            }
        }
        if (playedSound) {
            level.playSound(null, teleportPos.x, teleportPos.y, teleportPos.z,
                    SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS);
        }
    }

    private static boolean isAllowedToTeleportOwner(Entity owner, Level newLevel) {
        if (owner.level().dimension() == newLevel.dimension()) {
            return !(owner instanceof LivingEntity livingOwner)
                    ? owner.isAlive()
                    : livingOwner.isAlive() && !livingOwner.isSleeping();
        }
        return owner.canUsePortal(true);
    }

    private static @Nullable Entity resolve(ThrownEnderpearl pearl, UUID uuid) {
        return EntityReference.<Entity>of(uuid).getEntity(pearl.level(), Entity.class);
    }

    private static List<ThrownEnderpearl> snapshot() {
        return new ArrayList<>(OWNERS.keySet());
    }

    private static PearlKey keyOf(ThrownEnderpearl pearl) {
        Vec3 pos = pearl.position();
        Vec3 motion = pearl.getDeltaMovement();
        int flags = (pearl.isNoGravity() ? FLAG_NO_GRAVITY : 0) | (pearl.isInWater() ? FLAG_IN_WATER : 0);
        return new PearlKey(
                Double.doubleToLongBits(pos.x),
                Double.doubleToLongBits(pos.y),
                Double.doubleToLongBits(pos.z),
                Double.doubleToLongBits(motion.x),
                Double.doubleToLongBits(motion.y),
                Double.doubleToLongBits(motion.z),
                flags);
    }
}
