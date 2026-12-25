package fr.gherriy.relais.api.notification.dto;

import fr.gherriy.relais.api.cleapi.CleApi;

/** La clé d'API qui a créé l'envoi : son nom et son préfixe, jamais la clé complète ni son hash. */
public record CleUtiliseeResponse(String nom, String prefixe) {

    public static CleUtiliseeResponse depuis(CleApi cle) {
        return new CleUtiliseeResponse(cle.getNom(), cle.getPrefixe());
    }
}
