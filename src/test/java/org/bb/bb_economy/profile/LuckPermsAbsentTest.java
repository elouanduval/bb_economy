package org.bb.bb_economy.profile;

import org.bb.bb_economy.database.BankException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** LuckPerms n'est pas sur le classpath des tests (compileOnly) : c'est le cas d'un serveur ou il manque. */
class LuckPermsAbsentTest {

    @Test
    void aMissingLuckPermsIsReportedWithoutCrashing() {
        assertFalse(LuckPermsProfiles.isAvailable());
        assertThrows(BankException.class, () -> LuckPermsProfiles.activeProfileId(UUID.randomUUID()));
    }

    @Test
    void aSimulatedProfileReplacesLuckPerms() {
        try {
            LuckPermsProfiles.simulateProfile(1);
            assertEquals(1, LuckPermsProfiles.activeProfileId(UUID.randomUUID()));
        } finally {
            LuckPermsProfiles.simulateProfile(0);
        }
    }
}
