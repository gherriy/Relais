package fr.gherriy.relais.api.securite;

public class IdentifiantsInvalidesException extends RuntimeException {

    public IdentifiantsInvalidesException(Throwable cause) {
        super("Email ou mot de passe incorrect", cause);
    }
}
