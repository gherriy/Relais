package fr.gherriy.relais.api.notification.dto;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/**
 * Une notification donne soit son texte (sujet et contenu), soit un modèle et ses variables, jamais les deux.
 * Les erreurs sont rattachées aux champs concernés, pour garder le format { "erreurs": { "sujet": "..." } }.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = SujetEtContenuOuModeleValidator.class)
public @interface SujetEtContenuOuModele {

    String message() default "Indiquez soit un sujet et un contenu, soit un modèle";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
