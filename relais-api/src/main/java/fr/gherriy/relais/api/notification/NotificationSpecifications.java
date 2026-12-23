package fr.gherriy.relais.api.notification;

import java.util.Locale;
import java.util.UUID;

import org.springframework.data.jpa.domain.Specification;

import fr.gherriy.relais.api.notification.dto.FiltresNotifications;

/** Morceaux de requête combinables pour la liste des envois : seuls les filtres remplis sont ajoutés. */
final class NotificationSpecifications {

    private NotificationSpecifications() {
    }

    static Specification<Notification> correspondant(UUID compteId, FiltresNotifications filtres) {
        Specification<Notification> specification = duCompte(compteId);
        if (filtres.statut() != null) {
            specification = specification.and(aLeStatut(filtres.statut()));
        }
        if (filtres.canal() != null) {
            specification = specification.and(surLeCanal(filtres.canal()));
        }
        if (filtres.destinataire() != null && !filtres.destinataire().isBlank()) {
            specification = specification.and(destinataireContient(filtres.destinataire()));
        }
        return specification;
    }

    private static Specification<Notification> duCompte(UUID compteId) {
        return (notification, requete, criteres) -> criteres.equal(notification.get("compte").get("id"), compteId);
    }

    private static Specification<Notification> aLeStatut(StatutNotification statut) {
        return (notification, requete, criteres) -> criteres.equal(notification.get("statut"), statut);
    }

    private static Specification<Notification> surLeCanal(Canal canal) {
        return (notification, requete, criteres) -> criteres.equal(notification.get("canal"), canal);
    }

    /** Recherche partielle sans tenir compte des majuscules : « client » trouve « Client@exemple.fr ». */
    private static Specification<Notification> destinataireContient(String texte) {
        String motif = "%" + echapperJokers(texte.trim().toLowerCase(Locale.ROOT)) + "%";
        return (notification, requete, criteres) ->
                criteres.like(criteres.lower(notification.get("destinataire")), motif, '\\');
    }

    /** % et _ sont des jokers en SQL : on les échappe pour qu'ils soient cherchés comme de simples caractères. */
    private static String echapperJokers(String texte) {
        return texte.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
