package fr.gherriy.relais.api.modele;

/** Le code envoyé dans POST /v1/notifications ne correspond à aucun modèle du compte. */
public class ModeleInconnuException extends RuntimeException {

    public ModeleInconnuException(String code) {
        super("Aucun modèle n'a le code « " + code + " »");
    }
}
