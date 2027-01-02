package fr.gherriy.relais.api.notification.dto;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class SujetEtContenuOuModeleValidator
        implements ConstraintValidator<SujetEtContenuOuModele, CreationNotificationRequest> {

    @Override
    public boolean isValid(CreationNotificationRequest demande, ConstraintValidatorContext contexte) {
        if (demande == null) {
            return true;
        }
        contexte.disableDefaultConstraintViolation();
        if (demande.modele() != null) {
            boolean valide = true;
            if (demande.sujet() != null) {
                valide = erreur(contexte, "sujet", "Le sujet vient du modèle : ne l'envoyez pas avec un modèle");
            }
            if (demande.contenu() != null) {
                valide = erreur(contexte, "contenu", "Le contenu vient du modèle : ne l'envoyez pas avec un modèle");
            }
            return valide;
        }
        boolean valide = true;
        if (estVide(demande.sujet())) {
            valide = erreur(contexte, "sujet", "Le sujet est obligatoire");
        }
        if (estVide(demande.contenu())) {
            valide = erreur(contexte, "contenu", "Le contenu est obligatoire");
        }
        return valide;
    }

    private static boolean estVide(String valeur) {
        return valeur == null || valeur.isBlank();
    }

    private static boolean erreur(ConstraintValidatorContext contexte, String champ, String message) {
        contexte.buildConstraintViolationWithTemplate(message).addPropertyNode(champ).addConstraintViolation();
        return false;
    }
}
