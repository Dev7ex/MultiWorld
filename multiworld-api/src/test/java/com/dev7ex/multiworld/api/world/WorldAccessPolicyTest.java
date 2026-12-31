package com.dev7ex.multiworld.api.world;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class WorldAccessPolicyTest {

    private static final UUID FIRST = UUID.fromString("12345678-0000-0000-0000-000000000001");
    private static final UUID SECOND = UUID.fromString("12345678-0000-0000-0000-000000000002");

    @Test
    void openPolicyAllowsEveryone() {
        assertTrue(WorldAccessPolicy.OPEN.permits(FIRST));
        assertEquals(WorldAccessPolicy.OPEN, WorldAccessPolicy.decode(""));
    }

    @Test
    void blacklistTakesPrecedenceOverWhitelist() {
        final WorldAccessPolicy policy = WorldAccessPolicy.OPEN.withMember(true, FIRST, true)
                .withMember(false, FIRST, true).withEnabled(true, true).withEnabled(false, true);

        assertFalse(policy.permits(FIRST));
        assertFalse(policy.permits(SECOND));
        assertTrue(policy.withEnabled(false, false).permits(FIRST));
    }

    @Test
    void disabledListsDoNotRestrictAdmission() {
        final WorldAccessPolicy policy = WorldAccessPolicy.OPEN.withMember(false, FIRST, true);
        assertTrue(policy.permits(FIRST));
        assertFalse(policy.withEnabled(false, true).permits(FIRST));
    }

    @Test
    void snapshotIsImmutable() {
        final Set<UUID> members = new HashSet<>(Set.of(FIRST));
        final WorldAccessPolicy policy = new WorldAccessPolicy(true, false, members, Set.of());
        members.clear();
        assertTrue(policy.permits(FIRST));
        assertThrows(UnsupportedOperationException.class, () -> policy.whitelist().clear());
        assertFalse(policy.withMember(true, FIRST, false).permits(FIRST));
        assertTrue(policy.permits(FIRST));
    }

    @Test
    void codecRoundTrip() {
        final WorldAccessPolicy policy = new WorldAccessPolicy(true, true, Set.of(FIRST, SECOND), Set.of(SECOND));
        assertEquals(policy, WorldAccessPolicy.decode(policy.encode()));
    }

    @Test
    void malformedPolicyIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> WorldAccessPolicy.decode("wrong"));
        assertThrows(IllegalArgumentException.class, () -> WorldAccessPolicy.decode("1|0|1-1-1-1-1|"));
        assertThrows(IllegalArgumentException.class, () -> WorldAccessPolicy.decode("1|0|" + FIRST + ",|"));
    }
}
