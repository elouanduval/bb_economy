package org.bb.bb_economy;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Un reglage d'economie modifiable sans redemarrage : sa cle (la meme que dans config/bb_economy.toml et dans la
 * table bb_economy_config), ses bornes, sa valeur dans le fichier et la variable du mod qu'il alimente.
 */
public record ConfigSetting(String key, Kind kind, double min, double max,
                            Supplier<Object> fileValue, Consumer<Object> target) {

    public enum Kind { DECIMAL, INTEGER, BOOLEAN }

    /** Valeur typee (Double, Integer ou Boolean), vide si le texte est invalide ou hors bornes. */
    public Optional<Object> parse(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String text = raw.trim();
        if (kind == Kind.BOOLEAN) {
            if (text.equalsIgnoreCase("true")) {
                return Optional.of(Boolean.TRUE);
            }
            return text.equalsIgnoreCase("false") ? Optional.of(Boolean.FALSE) : Optional.empty();
        }
        try {
            BigDecimal number = new BigDecimal(text);
            if (number.compareTo(BigDecimal.valueOf(min)) < 0 || number.compareTo(BigDecimal.valueOf(max)) > 0) {
                return Optional.empty();
            }
            if (kind == Kind.INTEGER) {
                return Optional.of(number.intValueExact());
            }
            return number.stripTrailingZeros().scale() > 2 ? Optional.empty() : Optional.of(number.doubleValue());
        } catch (NumberFormatException | ArithmeticException e) {
            return Optional.empty();
        }
    }

    /** Ce qui est attendu, pour le message d'erreur d'une commande. */
    public String expected() {
        return switch (kind) {
            case BOOLEAN -> "true ou false";
            case INTEGER -> "un nombre entier de " + format(min) + " a " + format(max);
            case DECIMAL -> "un montant de " + format(min) + " a " + format(max) + " (2 decimales maximum)";
        };
    }

    /** Ecriture d'une valeur typee, telle qu'affichee et enregistree en base. */
    public static String format(Object value) {
        if (value instanceof Double number) {
            return BigDecimal.valueOf(number).stripTrailingZeros().toPlainString();
        }
        return String.valueOf(value);
    }
}
