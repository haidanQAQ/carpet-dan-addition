package com.haidan.carpetdan;

/**
 * Thread-local marker for an actual fishing loot roll. The open-water predicate is relaxed
 * only while this scope is active, so advancement and other entity-predicate checks outside
 * fishing loot generation keep vanilla behavior. A depth counter keeps nested rolls and
 * exception exits balanced.
 */
public final class FishingLootContext {
    private static final ThreadLocal<Integer> DEPTH = new ThreadLocal<>();

    private FishingLootContext() {
    }

    public static Scope open() {
        Integer current = DEPTH.get();
        DEPTH.set(current == null ? 1 : current + 1);
        return new Scope();
    }

    public static boolean isActive() {
        Integer current = DEPTH.get();
        return current != null && current > 0;
    }

    public static final class Scope implements AutoCloseable {
        private boolean closed;

        private Scope() {
        }

        @Override
        public void close() {
            if (this.closed) {
                return;
            }
            this.closed = true;
            Integer current = DEPTH.get();
            if (current == null || current <= 1) {
                DEPTH.remove();
            } else {
                DEPTH.set(current - 1);
            }
        }
    }
}
