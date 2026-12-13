package org.bb.bb_economy;

import com.mojang.logging.LogUtils;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;

/**
 * Configuration du mod. Le fichier config/bb_economy.toml donne les valeurs ; pour les reglages d'economie, la table
 * bb_economy_config (commune aux serveurs) passe devant. Les identifiants de la base restent dans le fichier.
 */
@Mod.EventBusSubscriber(modid = BB_Economy.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class Config {

    private static final Logger LOGGER = LogUtils.getLogger();

    public static volatile String DB_HOST;
    public static volatile int DB_PORT;
    public static volatile String DB_NAME;
    public static volatile String DB_USER;
    public static volatile String DB_PASSWORD;
    public static volatile double STARTING_BANK_BALANCE;
    public static volatile int STARTING_CASH_INVENTORY;
    public static volatile boolean GIVE_STARTER_WALLET;
    public static volatile boolean GIVE_STARTER_CARD;
    public static volatile int DEFAULT_CARD_PIN;
    public static volatile double DAILY_DEPOSIT_LIMIT;
    public static volatile double DAILY_WITHDRAW_LIMIT;
    public static volatile double DAILY_TRANSFER_LIMIT;
    public static volatile int WALLET_MAX_STORED_MONEY;
    public static volatile int PIN_MAX_ATTEMPTS = 3;
    public static volatile int PIN_LOCKOUT_SECONDS = 300;

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    private static final List<ConfigSetting> REGISTERED = new ArrayList<>();

    /** Valeurs lues dans la table bb_economy_config. */
    private static volatile Map<String, String> databaseValues = Map.of();

    private static final ForgeConfigSpec.ConfigValue<String> DB_HOST_VALUE =
            BUILDER.comment("Adresse du serveur MariaDB").define("database.host", "localhost");

    private static final ForgeConfigSpec.IntValue DB_PORT_VALUE =
            BUILDER.comment("Port MariaDB").defineInRange("database.port", 3306, 1, 65535);

    private static final ForgeConfigSpec.ConfigValue<String> DB_NAME_VALUE =
            BUILDER.comment("Nom de la base de donnees").define("database.name", "bb_economy");

    private static final ForgeConfigSpec.ConfigValue<String> DB_USER_VALUE =
            BUILDER.comment("Utilisateur MariaDB").define("database.user", "root");

    private static final ForgeConfigSpec.ConfigValue<String> DB_PASSWORD_VALUE =
            BUILDER.comment("Mot de passe MariaDB").define("database.password", "password");

    static {
        decimal("economy.startingBankBalance", "Argent sur le compte bancaire a la creation du compte joueur",
                100.0D, 0.0D, 1_000_000_000.0D, value -> STARTING_BANK_BALANCE = value);
        integer("economy.startingCashInInventory", "Nombre de billets donnes au joueur a la creation de son compte bancaire",
                0, 0, Integer.MAX_VALUE, value -> STARTING_CASH_INVENTORY = value);
        bool("economy.giveStarterWallet", "Donner un portefeuille au joueur a la creation de son compte bancaire",
                true, value -> GIVE_STARTER_WALLET = value);
        bool("economy.giveStarterCard", "Donner la carte bancaire au joueur a la creation de son compte (sinon : /bb_economy card regive)",
                true, value -> GIVE_STARTER_CARD = value);
        integer("economy.defaultCardPin", "Code PIN par defaut des nouvelles cartes bancaires",
                0, 0, 9999, value -> DEFAULT_CARD_PIN = value);
        decimal("economy.dailyDepositLimit", "Montant maximum depose par joueur sur une journee in-game",
                10000.0D, 0.0D, 1_000_000_000.0D, value -> DAILY_DEPOSIT_LIMIT = value);
        decimal("economy.dailyWithdrawLimit", "Montant maximum retire par joueur sur une journee in-game",
                10000.0D, 0.0D, 1_000_000_000.0D, value -> DAILY_WITHDRAW_LIMIT = value);
        decimal("economy.dailyTransferLimit", "Montant maximum vire depuis un compte personnel sur une journee in-game",
                10000.0D, 0.0D, 1_000_000_000.0D, value -> DAILY_TRANSFER_LIMIT = value);
        integer("economy.walletMaxStoredMoney", "Capacite maximale d'un portefeuille en billets",
                10000, 1, Integer.MAX_VALUE, value -> WALLET_MAX_STORED_MONEY = value);
        integer("economy.pin.maxAttempts", "Nombre de PIN errones avant verrouillage temporaire du compte",
                3, 1, 100, value -> PIN_MAX_ATTEMPTS = value);
        integer("economy.pin.lockoutSeconds", "Duree du verrouillage (en secondes reelles) apres trop de PIN errones",
                300, 1, 86_400, value -> PIN_LOCKOUT_SECONDS = value);
    }

    static final ForgeConfigSpec SPEC = BUILDER.build();

    /** Les reglages modifiables a chaud, dans l'ordre du fichier. */
    public static final List<ConfigSetting> SETTINGS = Collections.unmodifiableList(REGISTERED);

    private static void decimal(String key, String comment, double def, double min, double max, DoubleConsumer target) {
        ForgeConfigSpec.DoubleValue value = BUILDER.comment(comment).defineInRange(key, def, min, max);
        register(key, ConfigSetting.Kind.DECIMAL, min, max, value, raw -> target.accept((Double) raw));
    }

    private static void integer(String key, String comment, int def, int min, int max, IntConsumer target) {
        ForgeConfigSpec.IntValue value = BUILDER.comment(comment).defineInRange(key, def, min, max);
        register(key, ConfigSetting.Kind.INTEGER, min, max, value, raw -> target.accept((Integer) raw));
    }

    private static void bool(String key, String comment, boolean def, Consumer<Boolean> target) {
        ForgeConfigSpec.BooleanValue value = BUILDER.comment(comment).define(key, def);
        register(key, ConfigSetting.Kind.BOOLEAN, 0, 0, value, raw -> target.accept((Boolean) raw));
    }

    private static void register(String key, ConfigSetting.Kind kind, double min, double max,
                                 ForgeConfigSpec.ConfigValue<?> value, Consumer<Object> target) {
        REGISTERED.add(new ConfigSetting(key, kind, min, max, value::get, target));
    }

    public static Optional<ConfigSetting> setting(String key) {
        return SETTINGS.stream().filter(setting -> setting.key().equals(key)).findFirst();
    }

    /** Remplace les valeurs venant de la base et les applique aussitot. */
    public static synchronized void setDatabaseValues(Map<String, String> values) {
        databaseValues = Map.copyOf(values);
        apply();
    }

    /** Vrai si la valeur en vigueur de ce reglage vient de la base (et non du fichier). */
    public static boolean isFromDatabase(ConfigSetting setting) {
        return setting.parse(databaseValues.get(setting.key())).isPresent();
    }

    /** Valeur en vigueur, mise en forme. */
    public static String currentValue(ConfigSetting setting) {
        return ConfigSetting.format(effective(setting));
    }

    private static Object effective(ConfigSetting setting) {
        return setting.parse(databaseValues.get(setting.key())).orElseGet(setting.fileValue());
    }

    private static synchronized void apply() {
        for (ConfigSetting setting : SETTINGS) {
            String stored = databaseValues.get(setting.key());
            if (stored != null && setting.parse(stored).isEmpty()) {
                LOGGER.warn("Valeur invalide dans bb_economy_config pour {} : '{}' (attendu {}). Valeur du fichier utilisee.",
                        setting.key(), stored, setting.expected());
            }
            setting.target().accept(effective(setting));
        }
    }

    /** Chargement du fichier, puis chaque fois qu'il est modifie pendant que le serveur tourne. */
    @SubscribeEvent
    static void onLoad(final ModConfigEvent event) {
        if (event.getConfig().getSpec() != SPEC || event instanceof ModConfigEvent.Unloading) {
            return;
        }
        DB_HOST = DB_HOST_VALUE.get();
        DB_PORT = DB_PORT_VALUE.get();
        DB_NAME = DB_NAME_VALUE.get();
        DB_USER = DB_USER_VALUE.get();
        DB_PASSWORD = DB_PASSWORD_VALUE.get();
        apply();
    }
}
