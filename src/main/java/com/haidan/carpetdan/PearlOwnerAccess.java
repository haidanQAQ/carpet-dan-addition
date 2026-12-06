package com.haidan.carpetdan;

import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * Access to the stored {@code Projectile.owner} UUID without resolving the entity. The vanilla
 * {@code getOwner()} returns {@code null} once the owner is offline, which would make a merged
 * pearl lose track of who it belongs to, so mergePearl reads and rewrites the UUID directly.
 *
 * <p>Implemented by {@code ProjectileMergePearlMixin} on {@code Projectile}, so every projectile
 * carries it; only ender pearls are ever cast to it.</p>
 */
public interface PearlOwnerAccess {
    @Nullable
    UUID carpetdan$pearlOwnerUuid();

    void carpetdan$setPearlOwnerUuid(@Nullable UUID uuid);
}
