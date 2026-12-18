package com.haidan.carpetdan;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.monster.Endermite;
import net.minecraft.world.entity.projectile.Projectile;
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
import java.util.HashSet;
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
    private static final int FLAG_LEFT_OWNER = 4;
    private static final int FLAG_PORTAL_COOLDOWN = 8;

    /** Owner list per merged pearl (more than one entry = merged). Weak so unloaded pearls are not pinned. */
    private static final Map<ThrownEnderpearl, List<UUID>> OWNERS = new WeakHashMap<>();

    /** Last merge-index key of a pearl, so a moved pearl can drop its old entry. */
    private static final Map<ThrownEnderpearl, PearlKey> KEYS = new WeakHashMap<>();

    /** Exact position + motion + collision stage -> pearl, per level. */
    private static final Map<ServerLevel, Map<PearlKey, IndexEntry>> INDEX = new WeakHashMap<>();

    /** Monotonic entity-tick round per level; entries from an older round are not reused. */
    private static final Map<ServerLevel, Long> ROUNDS = new WeakHashMap<>();

    /** The currently running server, if any. Set by the extension after worlds are loaded. */
    private static @Nullable MinecraftServer activeServer;
    private static boolean serverClosing;

    /** The hit replay currently running on this thread, if any (the server ticks on one thread). */
    private static final ThreadLocal<@Nullable ReplayContext> CURRENT_REPLAY = new ThreadLocal<>();

    private record IndexEntry(ThrownEnderpearl pearl, long round) {
    }

    private MergedPearlTracker() {
    }

    /**
     * Called from the extension's {@code onServerLoadedWorlds}. State belongs to one server/save
     * lifecycle and is never carried over from a previous server.
     */
    public static void onServerStarted(MinecraftServer server) {
        if (activeServer != null && activeServer != server) {
            clearAll();
        }
        activeServer = server;
        serverClosing = false;
        ROUNDS.clear();
        INDEX.clear();
    }

    /** Called at server shutdown start: stop merging/indexing but keep owner data readable for saves. */
    public static void onServerClosed(MinecraftServer server) {
        if (activeServer == server) {
            serverClosing = true;
            INDEX.clear();
            ROUNDS.clear();
        }
    }

    /** Called after the server has finished saving and closing worlds; release all server-bound state. */
    public static void onServerDoneClosing(MinecraftServer server) {
        if (activeServer == server) {
            clearAll();
            activeServer = null;
            serverClosing = false;
        }
    }

    private static void clearAll() {
        OWNERS.clear();
        KEYS.clear();
        INDEX.clear();
        ROUNDS.clear();
        CURRENT_REPLAY.remove();
    }

    private static boolean belongsToActiveServer(ThrownEnderpearl pearl) {
        return pearl.level() instanceof ServerLevel level
                && activeServer != null
                && activeServer == level.getServer();
    }

    private static boolean belongsToRunningServer(ThrownEnderpearl pearl) {
        return belongsToActiveServer(pearl) && !serverClosing;
    }

    /** Called on the server thread at the start of each ServerLevel tick. */
    public static void onLevelTick(ServerLevel level) {
        if (activeServer == null || serverClosing || activeServer != level.getServer()) {
            return;
        }
        ROUNDS.merge(level, 1L, Long::sum);
    }

    private static long currentRound(ServerLevel level) {
        Long round = ROUNDS.get(level);
        return round == null ? 0L : round;
    }

    /**
     * Records owners removed from the live list by a synchronous death callback during one hit
     * replay. A death callback may restore a fake player's health and schedule its disconnect for a
     * later tick, so re-checking the entity alone is not enough to honor D-03 for duplicate UUIDs.
     */
    public static final class ReplayContext {
        private final ThrownEnderpearl pearl;
        private final @Nullable ReplayContext parent;
        private final Set<UUID> removedOwners = new HashSet<>();

        private ReplayContext(ThrownEnderpearl pearl, @Nullable ReplayContext parent) {
            this.pearl = pearl;
            this.parent = parent;
        }
    }

    /** Starts a replay scope for {@code pearl}; returns the previous scope so it can be restored. */
    public static @Nullable ReplayContext beginReplay(ThrownEnderpearl pearl) {
        ReplayContext previous = CURRENT_REPLAY.get();
        CURRENT_REPLAY.set(new ReplayContext(pearl, previous));
        return previous;
    }

    public static void endReplay(@Nullable ReplayContext previous) {
        if (previous == null) {
            CURRENT_REPLAY.remove();
        } else {
            CURRENT_REPLAY.set(previous);
        }
    }

    /**
     * Exact merge key. Positions and motion are compared bit-for-bit; there is deliberately no
     * epsilon, distance or speed tolerance, so ordinary gameplay pearls almost never merge.
     * Collision behaviour is folded into the key as well: the vanilla collision margin saturates
     * at tickCount 8, {@code leftOwner} changes the owner/vehicle exclusion, and portal cooldown
     * changes what the hit copies to its owners.
     */
    public record PearlKey(long x, long y, long z, long mx, long my, long mz,
                           int flags, int collisionStage, int ownerVehicleId) {
    }

    public static boolean isMerged(ThrownEnderpearl pearl) {
        if (!belongsToActiveServer(pearl)) {
            return false;
        }
        List<UUID> owners = OWNERS.get(pearl);
        return owners != null && owners.size() > 1;
    }

    /** The merged owner list, or {@code null} for a normal single-owner pearl. */
    public static @Nullable List<UUID> owners(ThrownEnderpearl pearl) {
        if (!belongsToActiveServer(pearl)) {
            return null;
        }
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

        boolean hasMerged = false;
        for (ThrownEnderpearl pearl : pearls) {
            if (isMerged(pearl)) {
                hasMerged = true;
                break;
            }
        }
        if (!hasMerged) {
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
     * identical pearl that already completed a tick in the same server tick.
     */
    public static void index(ThrownEnderpearl pearl) {
        if (!(pearl.level() instanceof ServerLevel level) || !belongsToRunningServer(pearl)) {
            return;
        }

        Map<PearlKey, IndexEntry> index = INDEX.computeIfAbsent(level, ignored -> new HashMap<>());
        PearlKey previousKey = KEYS.remove(pearl);
        if (previousKey != null) {
            IndexEntry oldEntry = index.get(previousKey);
            if (oldEntry != null && oldEntry.pearl == pearl) {
                index.remove(previousKey);
            }
        }

        if (!CarpetDanSettings.mergePearlAllowsSpeed(pearl.getDeltaMovement().length())) {
            // Below the configured threshold, or merging disabled by -1: leave the pearl
            // unindexed so it can neither start nor join a merge.
            return;
        }
        if (ownerUuid(pearl) == null) {
            // D-04: ownerless pearls never participate in merging.
            return;
        }

        PearlKey key = keyOf(pearl);
        if (key == null) {
            return;
        }
        long round = currentRound(level);

        IndexEntry entry = index.get(key);
        if (entry != null) {
            ThrownEnderpearl candidate = entry.pearl;
            if (candidate == pearl) {
                index.put(key, new IndexEntry(pearl, round));
                KEYS.put(pearl, key);
                return;
            }
            PearlKey candidateKey = entry.round == round ? keyOf(candidate) : null;
            if (candidate.isRemoved() || candidateKey == null || !key.equals(candidateKey)) {
                index.remove(key, entry);
                entry = null;
            }
        }

        if (entry == null) {
            index.put(key, new IndexEntry(pearl, round));
            KEYS.put(pearl, key);
            return;
        }

        merge(pearl, entry.pearl, key, index, round);
    }

    private static void merge(ThrownEnderpearl pearl, ThrownEnderpearl other, PearlKey key,
                              Map<PearlKey, IndexEntry> index, long round) {
        boolean pearlOwned = ownerUuid(pearl) != null;
        boolean otherOwned = ownerUuid(other) != null;
        // Keep an owned pearl as the representative, otherwise keep the one indexed first.
        ThrownEnderpearl keep = pearlOwned && !otherOwned ? pearl : other;
        ThrownEnderpearl drop = keep == pearl ? other : pearl;

        List<UUID> merged = mutableOwners(keep);
        merged.addAll(ownersOf(drop));
        OWNERS.put(keep, merged);
        KEYS.put(keep, key);
        index.put(key, new IndexEntry(keep, round));

        KEYS.remove(drop);
        OWNERS.remove(drop);
        drop.discard();
    }

    private static List<UUID> mutableOwners(ThrownEnderpearl pearl) {
        List<UUID> owners = OWNERS.get(pearl);
        if (owners != null) {
            return owners;
        }
        List<UUID> created = new ArrayList<>(2);
        UUID owner = ownerUuid(pearl);
        if (owner != null) {
            created.add(owner);
        }
        return created;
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
        if (!(pearl.level() instanceof ServerLevel level)) {
            return;
        }
        OWNERS.remove(pearl);
        PearlKey key = KEYS.remove(pearl);
        if (key != null) {
            Map<PearlKey, IndexEntry> index = INDEX.get(level);
            if (index != null) {
                IndexEntry entry = index.get(key);
                if (entry != null && entry.pearl == pearl) {
                    index.remove(key);
                }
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
        if (!belongsToRunningServer(pearl)) {
            return;
        }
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
        if (!pearlsVanish || OWNERS.isEmpty()) {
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
        if (OWNERS.isEmpty()) {
            return;
        }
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
        if (!owners.contains(uuid)) {
            // Idempotent cleanup: a repeated death/kill/logout callback must not re-run the work.
            return;
        }
        for (ReplayContext context = CURRENT_REPLAY.get(); context != null; context = context.parent) {
            if (context.pearl == pearl) {
                context.removedOwners.add(uuid);
            }
        }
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
     * One vanilla {@code Projectile.onHit} replay: the redirectable-projectile deflection, the
     * 0-damage entity hit / block {@code onProjectileHit} hook and the vanilla game event. Called
     * once per merged pearl before every owner is teleported.
     */
    public static void applyProjectileHit(ThrownEnderpearl pearl, ServerLevel level, HitResult hitResult) {
        PearlOwnerAccess access = (PearlOwnerAccess) pearl;
        if (hitResult.getType() == HitResult.Type.ENTITY) {
            EntityHitResult entityHit = (EntityHitResult) hitResult;
            Entity hit = entityHit.getEntity();
            if (hit.is(EntityTypeTags.REDIRECTABLE_PROJECTILE) && hit instanceof Projectile projectile) {
                access.carpetdan$invokeOnRedirectProjectile(projectile);
            }
            access.carpetdan$invokeOnHitEntity(entityHit);
            level.gameEvent(GameEvent.PROJECTILE_LAND, hitResult.getLocation(), GameEvent.Context.of(pearl, null));
        } else if (hitResult.getType() == HitResult.Type.BLOCK) {
            BlockHitResult blockHit = (BlockHitResult) hitResult;
            access.carpetdan$invokeOnHitBlock(blockHit);
            BlockPos pos = blockHit.getBlockPos();
            BlockState state = level.getBlockState(pos);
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
        ReplayContext replay = CURRENT_REPLAY.get();
        for (UUID uuid : owners) {
            if (pearl.isRemoved()) {
                // A synchronous death callback already discarded the pearl; stop replaying.
                break;
            }
            if (replay != null && replay.pearl == pearl && replay.removedOwners.contains(uuid)) {
                // D-03: a death callback already removed this UUID from the live owner list; an
                // identical UUID later in the snapshot must not replay (fake-player die restores HP).
                continue;
            }
            Entity owner = resolve(pearl, uuid);
            if (owner == null || owner.isRemoved() || !isAllowedToTeleportOwner(owner, level)) {
                continue;
            }
            if (owner instanceof ServerPlayer player) {
                if (player.connection == null || !player.connection.isAcceptingMessages()) {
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

    private static @Nullable PearlKey keyOf(ThrownEnderpearl pearl) {
        if (ownerUuid(pearl) == null) {
            return null;
        }
        Vec3 pos = pearl.position();
        Vec3 motion = pearl.getDeltaMovement();
        boolean leftOwner = ((PearlOwnerAccess) pearl).carpetdan$hasLeftOwner();
        int flags = (pearl.isNoGravity() ? FLAG_NO_GRAVITY : 0)
                | (pearl.isInWater() ? FLAG_IN_WATER : 0)
                | (leftOwner ? FLAG_LEFT_OWNER : 0)
                | (pearl.isOnPortalCooldown() ? FLAG_PORTAL_COOLDOWN : 0);
        int ownerVehicleId = 0;
        if (!leftOwner) {
            Entity owner = pearl.getOwner();
            if (owner != null) {
                Entity root = owner.getRootVehicle();
                ownerVehicleId = root == null ? 0 : root.getId();
            }
        }
        return new PearlKey(
                Double.doubleToLongBits(pos.x),
                Double.doubleToLongBits(pos.y),
                Double.doubleToLongBits(pos.z),
                Double.doubleToLongBits(motion.x),
                Double.doubleToLongBits(motion.y),
                Double.doubleToLongBits(motion.z),
                flags,
                Math.min(pearl.tickCount, 8),
                ownerVehicleId);
    }
}
