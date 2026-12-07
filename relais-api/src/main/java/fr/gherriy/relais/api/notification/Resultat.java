package fr.gherriy.relais.api.notification;

/** Résultat d'une tentative d'envoi, tel que relais-envoi le publie sur notifications.statuts. */
public enum Resultat {
    ENVOYE,
    NOUVEL_ESSAI,
    ECHEC
}
