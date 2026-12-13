package org.bb.bb_economy.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/** Table bb_economy_config : une ligne par reglage remplace. Sans dependance a Minecraft. */
public final class ConfigStore {

    private final BankLedger.ConnectionSource source;

    public ConfigStore(BankLedger.ConnectionSource source) {
        this.source = source;
    }

    public Map<String, String> loadAll() {
        try (Connection conn = source.open();
             PreparedStatement stmt = conn.prepareStatement("SELECT config_key, config_value FROM bb_economy_config");
             ResultSet rs = stmt.executeQuery()) {
            Map<String, String> values = new HashMap<>();
            while (rs.next()) {
                values.put(rs.getString(1), rs.getString(2));
            }
            return values;
        } catch (SQLException e) {
            throw new BankException("Erreur base de donnees : " + e.getMessage(), e);
        }
    }

    public void put(String key, String value) {
        try (Connection conn = source.open();
             PreparedStatement stmt = conn.prepareStatement(
                     "INSERT INTO bb_economy_config (config_key, config_value) VALUES (?, ?) "
                             + "ON DUPLICATE KEY UPDATE config_value = VALUES(config_value)")) {
            stmt.setString(1, key);
            stmt.setString(2, value);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new BankException("Erreur base de donnees : " + e.getMessage(), e);
        }
    }

    /** Vrai si une ligne a ete supprimee. */
    public boolean delete(String key) {
        try (Connection conn = source.open();
             PreparedStatement stmt = conn.prepareStatement("DELETE FROM bb_economy_config WHERE config_key = ?")) {
            stmt.setString(1, key);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new BankException("Erreur base de donnees : " + e.getMessage(), e);
        }
    }
}
