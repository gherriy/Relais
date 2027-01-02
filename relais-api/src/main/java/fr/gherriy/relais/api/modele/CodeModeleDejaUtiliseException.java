package fr.gherriy.relais.api.modele;

public class CodeModeleDejaUtiliseException extends RuntimeException {

    public CodeModeleDejaUtiliseException(String code) {
        super("Un autre modèle utilise déjà le code « " + code + " »");
    }
}
