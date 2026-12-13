package org.bb.bb_economy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigSettingTest {

    private static ConfigSetting setting(String key) {
        return Config.setting(key).orElseThrow();
    }

    @AfterEach
    void forgetDatabaseValues() {
        // Sans fichier charge (tests), seule une table complete peut etre appliquee : on remet des valeurs neutres.
        Config.setDatabaseValues(allSettings());
    }

    private static Map<String, String> allSettings() {
        Map<String, String> values = new HashMap<>();
        for (ConfigSetting setting : Config.SETTINGS) {
            values.put(setting.key(), setting.kind() == ConfigSetting.Kind.BOOLEAN ? "true" : "100");
        }
        return values;
    }

    @Test
    void valuesOutsideTheRangeOrOfTheWrongTypeAreRefused() {
        assertEquals(Optional.empty(), setting("economy.pin.maxAttempts").parse("0"));
        assertEquals(Optional.empty(), setting("economy.pin.maxAttempts").parse("2.5"));
        assertEquals(Optional.empty(), setting("economy.dailyWithdrawLimit").parse("-1"));
        assertEquals(Optional.empty(), setting("economy.dailyWithdrawLimit").parse("10.005"));
        assertEquals(Optional.empty(), setting("economy.dailyWithdrawLimit").parse("beaucoup"));
        assertEquals(Optional.empty(), setting("economy.giveStarterCard").parse("oui"));
    }

    @Test
    void validValuesAreTyped() {
        assertEquals(Optional.of(5), setting("economy.pin.maxAttempts").parse("5"));
        assertEquals(Optional.of(250.5), setting("economy.dailyWithdrawLimit").parse("250.50"));
        assertEquals(Optional.of(Boolean.FALSE), setting("economy.giveStarterCard").parse("FALSE"));
    }

    @Test
    void databaseValuesReachTheModVariables() {
        Map<String, String> values = allSettings();
        values.put("economy.dailyWithdrawLimit", "2500");
        values.put("economy.giveStarterWallet", "false");

        Config.setDatabaseValues(values);

        assertEquals(2500.0, Config.DAILY_WITHDRAW_LIMIT);
        assertEquals(false, Config.GIVE_STARTER_WALLET);
        assertTrue(Config.isFromDatabase(setting("economy.dailyWithdrawLimit")));
        assertEquals("2500", Config.currentValue(setting("economy.dailyWithdrawLimit")));
    }

    @Test
    void theDatabaseCredentialsCannotBeChangedFromTheDatabase() {
        assertTrue(Config.SETTINGS.stream().noneMatch(setting -> setting.key().startsWith("database.")));
    }
}
