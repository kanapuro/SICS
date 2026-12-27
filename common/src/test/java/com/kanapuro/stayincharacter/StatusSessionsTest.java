package com.kanapuro.stayincharacter;

import static com.kanapuro.stayincharacter.StatusSessions.Result.*;
import static com.kanapuro.stayincharacter.StayInCharacter.Status.*;
import static org.junit.jupiter.api.Assertions.*;

import com.kanapuro.stayincharacter.StayInCharacter.Status;
import java.util.HashMap;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class StatusSessionsTest {
    private final StatusSessions sessions = new StatusSessions();
    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    @Test
    void onlyBroadcastChangesAndLimitEachPlayerSeparately() {
        assertEquals(CHANGED, sessions.update(alice, IC, 0));
        assertEquals(UNCHANGED, sessions.update(alice, IC, 1));
        assertEquals(TOO_SOON, sessions.update(alice, OOC, 4));
        assertEquals(IC, sessions.get(alice));
        assertEquals(CHANGED, sessions.update(bob, OOC, 4));
        assertEquals(CHANGED, sessions.update(alice, OOC, 5));
    }

    @Test
    void clearingDoesNotBypassCooldownOrSendEmptyMarkersOnLogin() {
        sessions.update(alice, IC, 0);
        sessions.update(bob, OOC, 0);
        assertEquals(CHANGED, sessions.update(alice, NONE, 5));
        assertEquals(TOO_SOON, sessions.update(alice, IC, 6));
        var snapshot = new HashMap<UUID, Status>();
        sessions.forEachActive(snapshot::put);
        assertEquals(java.util.Map.of(bob, OOC), snapshot);
        assertFalse(sessions.logout(alice));
    }

    @Test
    void logoutAndShutdownForgetMarkersAndCooldowns() {
        sessions.update(alice, IC, 10);
        assertTrue(sessions.logout(alice));
        assertEquals(NONE, sessions.get(alice));
        assertEquals(CHANGED, sessions.update(alice, OOC, 11));
        sessions.clear();
        assertEquals(NONE, sessions.get(alice));
        assertEquals(CHANGED, sessions.update(alice, IC, 0));
    }

    @Test
    void unknownWireValuesCannotClearAMarker() {
        assertEquals(NONE, Status.byId((byte) 0));
        assertEquals(IC, Status.byId((byte) 1));
        assertEquals(OOC, Status.byId((byte) 2));
        assertThrows(IllegalArgumentException.class, () -> Status.byId((byte) -1));
        assertThrows(IllegalArgumentException.class, () -> Status.byId((byte) 3));
    }
}
