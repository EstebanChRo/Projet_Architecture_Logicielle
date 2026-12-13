package com.architecture.rest.common;

import com.architecture.exception.ChevauchementLocationException;
import com.architecture.exception.ClientDejaExistantException;
import com.architecture.exception.ExceptionMetier;
import com.architecture.exception.PermisDejaUtiliseException;
import com.architecture.exception.RessourceIntrouvableException;
import com.architecture.exception.VehiculeDejaExistantException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.Map;
import java.util.stream.Collectors;

/**
 * Traduit les exceptions en réponses HTTP au format Problem Details (RFC 9457).
 * <ul>
 *     <li>400 : requête syntaxiquement invalide (Bean Validation, JSON illisible, invariant du domaine
 *     violé par la saisie : {@link IllegalArgumentException})</li>
 *     <li>404 : ressource introuvable</li>
 *     <li>409 : conflit avec une ressource existante (unicité, chevauchement de location)</li>
 *     <li>422 : requête valide mais refusée par une règle métier (transition d'état interdite...)</li>
 *     <li>500 : erreur inattendue, sans fuite de détail technique vers le client</li>
 * </ul>
 * Les erreurs propres à Spring MVC (corps illisible, paramètre mal typé, méthode non supportée...)
 * sont gérées par {@link ResponseEntityExceptionHandler}, au même format.
 */
@RestControllerAdvice(basePackages = "com.architecture.rest")
public class RestExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(RestExceptionHandler.class);

    /** Nom de la propriété portant le type d'erreur, exploitable par les clients de l'API. */
    static final String CODE = "code";

    @ExceptionHandler(ExceptionMetier.class)
    public ProblemDetail handleExceptionMetier(ExceptionMetier exception) {
        HttpStatus status = statusOf(exception);
        LOGGER.debug("Règle métier violée ({}) : {}", status, exception.getMessage());
        return problem(status, exception.getMessage(), exception.getClass().getSimpleName());
    }

    /** Le domaine signale par {@link IllegalArgumentException} une saisie qui viole ses invariants. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleIllegalArgument(IllegalArgumentException exception) {
        LOGGER.debug("Requête invalide : {}", exception.getMessage());
        return problem(HttpStatus.BAD_REQUEST, exception.getMessage(), "RequeteInvalide");
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception exception) {
        LOGGER.error("Erreur inattendue lors du traitement de la requête", exception);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Une erreur interne est survenue.", "ErreurInterne");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(@NonNull MethodArgumentNotValidException exception,
                                                                  @NonNull HttpHeaders headers,
                                                                  @NonNull HttpStatusCode status,
                                                                  @NonNull WebRequest request) {
        ProblemDetail body = problem(HttpStatus.BAD_REQUEST, "La requête contient des champs invalides.", "ValidationEchouee");
        Map<String, String> erreurs = exception.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        FieldError::getField,
                        fieldError -> String.valueOf(fieldError.getDefaultMessage()),
                        (premier, second) -> premier + " ; " + second));
        body.setProperty("erreurs", erreurs);
        return handleExceptionInternal(exception, body, headers, HttpStatus.BAD_REQUEST, request);
    }

    static HttpStatus statusOf(ExceptionMetier exception) {
        return switch (exception) {
            case RessourceIntrouvableException ignored -> HttpStatus.NOT_FOUND;
            case ClientDejaExistantException ignored -> HttpStatus.CONFLICT;
            case PermisDejaUtiliseException ignored -> HttpStatus.CONFLICT;
            case VehiculeDejaExistantException ignored -> HttpStatus.CONFLICT;
            case ChevauchementLocationException ignored -> HttpStatus.CONFLICT;
            default -> HttpStatus.UNPROCESSABLE_ENTITY;
        };
    }

    private static ProblemDetail problem(HttpStatus status, String detail, String code) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty(CODE, code);
        return problem;
    }
}
