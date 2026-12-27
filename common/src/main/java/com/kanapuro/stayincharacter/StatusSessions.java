package com.kanapuro.stayincharacter;

import com.kanapuro.stayincharacter.StayInCharacter.Status;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

// Both loaders apply changes on the server thread.
final class StatusSessions {
    private static final int CHANGE_INTERVAL_TICKS = 5;

    enum Result { CHANGED, UNCHANGED, TOO_SOON }

    private record Entry(Status status, int tick) {}

    private final Map<UUID, Entry> sessions = new HashMap<>();

    Status get(UUID id) {
        Entry entry = sessions.get(id);
        return entry == null ? Status.NONE : entry.status();
    }

    Result update(UUID id, Status status, int tick) {
        if (get(id) == status) {
            return Result.UNCHANGED;
        }
        Entry previous = sessions.get(id);
        if (previous != null && tick - previous.tick() < CHANGE_INTERVAL_TICKS) {
            return Result.TOO_SOON;
        }
        // Keep the timestamp when a player clears their marker.
        sessions.put(id, new Entry(status, tick));
        return Result.CHANGED;
    }

    void forEachActive(BiConsumer<UUID, Status> send) {
        sessions.forEach((id, entry) -> {
            if (entry.status() != Status.NONE) {
                send.accept(id, entry.status());
            }
        });
    }

    boolean logout(UUID id) {
        Entry removed = sessions.remove(id);
        return removed != null && removed.status() != Status.NONE;
    }

    void clear() {
        sessions.clear();
    }
}
