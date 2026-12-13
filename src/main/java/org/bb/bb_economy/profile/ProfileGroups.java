package org.bb.bb_economy.profile;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Nom des groupes LuckPerms que le plugin des profils (BB_Persona) pose sur le joueur :
 * {@code pf-<16 premiers caracteres hexadecimaux de l'UUID>-<numero du profil>}. Sans dependance a Minecraft ni a
 * LuckPerms, pour pouvoir etre teste.
 */
public final class ProfileGroups {

    private static final Pattern GROUP = Pattern.compile("pf-([0-9a-f]{16})-([1-9][0-9]{0,8})");

    private ProfileGroups() {
    }

    /** Debut de l'UUID tel qu'il apparait dans le nom du groupe. */
    static String uuidPart(UUID playerUuid) {
        return playerUuid.toString().replace("-", "").substring(0, 16);
    }

    /**
     * Numeros de profil designes par les groupes du joueur. Les groupes d'un autre compte (UUID different) et les
     * groupes ordinaires sont ignores.
     */
    public static List<Integer> profileIds(UUID playerUuid, Collection<String> groupNames) {
        String expected = uuidPart(playerUuid);
        return groupNames.stream()
                .map(GROUP::matcher)
                .filter(Matcher::matches)
                .filter(matcher -> matcher.group(1).equals(expected))
                .map(matcher -> Integer.parseInt(matcher.group(2)))
                .distinct()
                .sorted()
                .toList();
    }
}
