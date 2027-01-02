package fr.gherriy.relais.api.modele;

public class ObjetTropLongException extends RuntimeException {

    public ObjetTropLongException() {
        super("Une fois les variables remplacées, l'objet dépasse 255 caractères");
    }
}
