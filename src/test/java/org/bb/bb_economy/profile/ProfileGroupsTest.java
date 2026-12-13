package org.bb.bb_economy.profile;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProfileGroupsTest {

    private static final UUID PLAYER = UUID.fromString("1a2b3c4d-5e6f-7a8b-9c0d-1e2f3a4b5c6d");

    @Test
    void readsTheProfileNumberFromTheGroupOfTheDocumentation() {
        assertEquals(List.of(12), ProfileGroups.profileIds(PLAYER,
                List.of("default", "vip", "profil-base", "pf-1a2b3c4d5e6f7a8b-12")));
    }

    @Test
    void ignoresOrdinaryGroupsAndGroupsOfAnotherAccount() {
        assertEquals(List.of(), ProfileGroups.profileIds(PLAYER, List.of(
                "staff", "pf-ffffffffffffffff-12", "pf-1a2b3c4d5e6f7a8b-", "pf-1a2b3c4d5e6f7a8b-0",
                "pf-1a2b3c4d5e6f7a8b-12-bis", "pf-1a2b3c4d5e6f7a8b-99999999999")));
    }

    @Test
    void reportsEveryProfileSoThatAnAmbiguityCanBeRefused() {
        assertEquals(List.of(12, 13), ProfileGroups.profileIds(PLAYER,
                List.of("pf-1a2b3c4d5e6f7a8b-13", "pf-1a2b3c4d5e6f7a8b-12")));
    }
}
