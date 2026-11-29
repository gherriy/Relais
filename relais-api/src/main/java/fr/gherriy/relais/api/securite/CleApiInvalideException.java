package fr.gherriy.relais.api.securite;

public class CleApiInvalideException extends RuntimeException {

    public CleApiInvalideException() {
        super("Clé d'API manquante ou invalide");
    }
}
