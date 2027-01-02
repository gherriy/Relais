package fr.gherriy.relais.api.modele;

/** Objet et message d'un modèle, une fois les variables remplacées. */
public record ModeleRendu(String sujet, String contenu) {

    // Le contenu peut contenir des données personnelles : il ne doit pas apparaître dans les logs.
    @Override
    public String toString() {
        return "ModeleRendu[...]";
    }
}
