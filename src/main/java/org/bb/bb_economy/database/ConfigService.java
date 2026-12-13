package org.bb.bb_economy.database;

import org.bb.bb_economy.Config;
import org.bb.bb_economy.ConfigSetting;

/**
 * Lien entre la table bb_economy_config et la configuration en memoire. Les methodes sont synchronisees : une
 * relecture periodique lancee avant une commande ne peut pas reappliquer l'ancienne valeur apres elle.
 */
public final class ConfigService {

    private static final ConfigStore STORE = new ConfigStore(DatabaseManager::getConnection);

    private ConfigService() {
    }

    /** Relit la table et applique ses valeurs. */
    public static synchronized void reload() {
        Config.setDatabaseValues(STORE.loadAll());
    }

    /** Enregistre une valeur deja validee par {@link ConfigSetting#parse}. */
    public static synchronized void set(ConfigSetting setting, Object value) {
        STORE.put(setting.key(), ConfigSetting.format(value));
        reload();
    }

    /** Supprime la valeur en base : le reglage reprend celle du fichier. Faux s'il n'y en avait pas. */
    public static synchronized boolean reset(ConfigSetting setting) {
        boolean removed = STORE.delete(setting.key());
        reload();
        return removed;
    }
}
