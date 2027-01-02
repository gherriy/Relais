package fr.gherriy.relais.api.commun;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import fr.gherriy.relais.api.cleapi.CleApiIntrouvableException;
import fr.gherriy.relais.api.compte.CompteIntrouvableException;
import fr.gherriy.relais.api.compte.EmailDejaUtiliseException;
import fr.gherriy.relais.api.modele.CodeModeleDejaUtiliseException;
import fr.gherriy.relais.api.modele.ModeleInconnuException;
import fr.gherriy.relais.api.modele.ModeleIntrouvableException;
import fr.gherriy.relais.api.modele.ObjetTropLongException;
import fr.gherriy.relais.api.modele.VariablesManquantesException;
import fr.gherriy.relais.api.notification.NotificationIntrouvableException;
import fr.gherriy.relais.api.notification.NotificationPasEnEchecException;
import fr.gherriy.relais.api.securite.CleApiInvalideException;
import fr.gherriy.relais.api.securite.IdentifiantsInvalidesException;

@RestControllerAdvice
public class GestionnaireErreurs extends ResponseEntityExceptionHandler {

    @ExceptionHandler(EmailDejaUtiliseException.class)
    ProblemDetail emailDejaUtilise(EmailDejaUtiliseException exception) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        probleme.setTitle("Email déjà utilisé");
        return probleme;
    }

    @ExceptionHandler(CleApiIntrouvableException.class)
    ProblemDetail cleApiIntrouvable(CleApiIntrouvableException exception) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        probleme.setTitle("Clé d'API introuvable");
        return probleme;
    }

    @ExceptionHandler(CompteIntrouvableException.class)
    ProblemDetail compteIntrouvable(CompteIntrouvableException exception) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        probleme.setTitle("Compte introuvable");
        return probleme;
    }

    @ExceptionHandler(NotificationIntrouvableException.class)
    ProblemDetail notificationIntrouvable(NotificationIntrouvableException exception) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        probleme.setTitle("Notification introuvable");
        return probleme;
    }

    @ExceptionHandler(NotificationPasEnEchecException.class)
    ProblemDetail notificationPasEnEchec(NotificationPasEnEchecException exception) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        probleme.setTitle("Relance impossible");
        return probleme;
    }

    @ExceptionHandler(ModeleIntrouvableException.class)
    ProblemDetail modeleIntrouvable(ModeleIntrouvableException exception) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        probleme.setTitle("Modèle introuvable");
        return probleme;
    }

    @ExceptionHandler(CodeModeleDejaUtiliseException.class)
    ProblemDetail codeModeleDejaUtilise(CodeModeleDejaUtiliseException exception) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        probleme.setTitle("Code déjà utilisé");
        return probleme;
    }

    /** Un code de modèle inconnu dans le corps de la requête est une erreur de saisie (400), pas une URL absente. */
    @ExceptionHandler(ModeleInconnuException.class)
    ProblemDetail modeleInconnu(ModeleInconnuException exception) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
        probleme.setTitle("Modèle inconnu");
        return probleme;
    }

    @ExceptionHandler(VariablesManquantesException.class)
    ProblemDetail variablesManquantes(VariablesManquantesException exception) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
        probleme.setTitle("Variables manquantes");
        probleme.setProperty("variablesManquantes", exception.getVariables());
        return probleme;
    }

    @ExceptionHandler(ObjetTropLongException.class)
    ProblemDetail objetTropLong(ObjetTropLongException exception) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
        probleme.setTitle("Objet trop long");
        return probleme;
    }

    @ExceptionHandler(CleApiInvalideException.class)
    ProblemDetail cleApiInvalide(CleApiInvalideException exception) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, exception.getMessage());
        probleme.setTitle("Clé d'API invalide");
        return probleme;
    }

    @ExceptionHandler(IdentifiantsInvalidesException.class)
    ProblemDetail identifiantsInvalides(IdentifiantsInvalidesException exception) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, exception.getMessage());
        probleme.setTitle("Identifiants invalides");
        return probleme;
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors()
                .forEach(erreur -> erreurs.putIfAbsent(erreur.getField(), messageDe(erreur)));
        ProblemDetail probleme = exception.getBody();
        probleme.setDetail("Un ou plusieurs champs sont invalides");
        probleme.setProperty("erreurs", erreurs);
        return handleExceptionInternal(exception, probleme, headers, status, request);
    }

    /**
     * Une valeur impossible à convertir (ex. statut=PERDU) produit un message Spring technique, en anglais,
     * qui cite nos classes Java : on le remplace par un message neutre.
     */
    private static String messageDe(FieldError erreur) {
        return erreur.isBindingFailure() ? "Valeur invalide" : erreur.getDefaultMessage();
    }
}
