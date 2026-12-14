package org.bb.bb_economy.profile;

import com.mojang.logging.LogUtils;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.NodeType;
import net.luckperms.api.node.types.InheritanceNode;
import org.bb.bb_economy.database.BankException;
import org.slf4j.Logger;

import java.util.List;
import java.util.UUID;

/**
 * Profil RP actif d'un joueur, lu dans LuckPerms (seul endroit du mod qui parle a LuckPerms). La lecture se fait en
 * memoire, sans requete en base, et peut etre appelee depuis n'importe quel thread.
 */
public final class LuckPermsProfiles {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Profil rendu a tous les joueurs pour tester sans LuckPerms ; 0 = aucune simulation. */
    private static volatile int simulatedProfileId;

    private LuckPermsProfiles() {
    }

    /**
     * Donne le meme numero de profil a tous les joueurs, sans interroger LuckPerms. Reserve a l'environnement de
     * developpement : LuckPerms ne se charge pas sur un client (partie solo), aucun compte n'y serait utilisable.
     */
    public static void simulateProfile(int profileId) {
        simulatedProfileId = profileId;
    }

    /**
     * Numero du profil actif du joueur, ou -1 s'il n'en a pas (joueur au lobby, hors ligne). Si plusieurs groupes de
     * profil sont presents, le profil est ambigu : on retourne -1 plutot que de choisir un compte au hasard.
     *
     * @throws BankException si LuckPerms n'est pas disponible
     */
    public static int activeProfileId(UUID playerUuid) {
        if (simulatedProfileId > 0) {
            return simulatedProfileId;
        }
        List<Integer> ids = ProfileGroups.profileIds(playerUuid, groupNames(playerUuid));
        if (ids.size() > 1) {
            LOGGER.warn("Plusieurs groupes de profil pour {} ({}) : aucun profil retenu.", playerUuid, ids);
            return -1;
        }
        return ids.isEmpty() ? -1 : ids.get(0);
    }

    /** Vrai si l'API LuckPerms repond. */
    public static boolean isAvailable() {
        try {
            LuckPermsProvider.get();
            return true;
        } catch (IllegalStateException | NoClassDefFoundError e) {
            return false;
        }
    }

    private static List<String> groupNames(UUID playerUuid) {
        try {
            User user = LuckPermsProvider.get().getUserManager().getUser(playerUuid);
            if (user == null) {
                return List.of();
            }
            return user.getNodes(NodeType.INHERITANCE).stream()
                    .filter(node -> node.getValue() && !node.hasExpired())
                    .map(InheritanceNode::getGroupName)
                    .toList();
        } catch (IllegalStateException | NoClassDefFoundError e) {
            throw new BankException("LuckPerms indisponible", e);
        }
    }
}
