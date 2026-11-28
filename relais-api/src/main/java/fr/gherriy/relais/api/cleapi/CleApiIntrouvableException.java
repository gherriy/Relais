package fr.gherriy.relais.api.cleapi;

public class CleApiIntrouvableException extends RuntimeException {

    public CleApiIntrouvableException() {
        super("Clé d'API introuvable");
    }
}
