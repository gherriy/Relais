package fr.gherriy.relais.api.compte;

public class CompteIntrouvableException extends RuntimeException {

    public CompteIntrouvableException() {
        super("Compte introuvable");
    }
}
