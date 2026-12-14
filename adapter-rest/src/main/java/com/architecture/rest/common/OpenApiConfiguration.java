package com.architecture.rest.common;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MapSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

/**
 * Documentation OpenAPI de l'API REST, servie par springdoc :
 * description JSON sur {@code /v3/api-docs}, interface Swagger UI sur {@code /swagger-ui.html}.
 * <p>
 * Les erreurs suivent le format Problem Details (RFC 9457) produit par {@link RestExceptionHandler}.
 * Les réponses d'erreur sont déclarées une fois dans les composants ; les controllers y font référence
 * ({@code @ApiResponse(ref = ...)}) pour les codes propres à chaque opération (404, 409, 422).
 * Les codes communs à toutes les opérations (400, 500) sont ajoutés par {@link #reponsesCommunes()}.
 */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfiguration {

    /** Références utilisables dans {@code @ApiResponse(ref = ...)}. */
    public static final String NOT_FOUND = "#/components/responses/NotFound";
    public static final String CONFLICT = "#/components/responses/Conflict";
    public static final String UNPROCESSABLE = "#/components/responses/UnprocessableEntity";

    private static final String BAD_REQUEST = "#/components/responses/BadRequest";
    private static final String INTERNAL_ERROR = "#/components/responses/InternalServerError";
    private static final String PROBLEM_JSON = "application/problem+json";

    @Bean
    OpenAPI locationOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("API de location de véhicules")
                        .version("v1")
                        .description("""
                                Gestion des clients, du parc de véhicules et des contrats de location.

                                Les statuts (véhicule, contrat) ne sont jamais saisis : ils évoluent par les actions \
                                dédiées (démarrage, clôture, annulation, panne, réparation) et par les traitements \
                                planifiés (retards). Les erreurs suivent le format Problem Details (RFC 9457) ; \
                                la propriété `code` donne le type d'erreur métier."""))
                .addTagsItem(new Tag().name("Clients").description("Personnes physiques pouvant louer un véhicule"))
                .addTagsItem(new Tag().name("Véhicules").description("Parc de véhicules et changements d'état"))
                .addTagsItem(new Tag().name("Contrats").description("Contrats de location et leur cycle de vie"))
                .components(new Components()
                        .addSchemas("ProblemDetail", problemDetailSchema())
                        .addResponses("BadRequest", erreur(
                                "Requête invalide : champ manquant ou mal formé, ou saisie refusée par une règle de format "
                                        + "(immatriculation, dates...)"))
                        .addResponses("NotFound", erreur("Ressource introuvable"))
                        .addResponses("Conflict", erreur(
                                "Conflit avec d'autres ressources : unicité (client, permis, immatriculation), "
                                        + "chevauchement de location, ou suppression d'une ressource liée à des contrats actifs"))
                        .addResponses("UnprocessableEntity", erreur(
                                "Requête refusée par une règle métier : transition d'état interdite, véhicule en panne "
                                        + "ou déjà en location..."))
                        .addResponses("InternalServerError", erreur("Erreur interne inattendue")));
    }

    /** Ajoute à chaque opération les réponses 400 et 500, communes à toute l'API. */
    @Bean
    OpenApiCustomizer reponsesCommunes() {
        return openApi -> openApi.getPaths().values().forEach(path -> path.readOperations().forEach(operation -> {
            operation.getResponses().putIfAbsent("400", new ApiResponse().$ref(BAD_REQUEST));
            operation.getResponses().putIfAbsent("500", new ApiResponse().$ref(INTERNAL_ERROR));
        }));
    }

    /** Schéma du JSON réellement produit (Jackson aplatit les propriétés additionnelles de ProblemDetail). */
    private static Schema<?> problemDetailSchema() {
        return new ObjectSchema()
                .description("Erreur au format Problem Details (RFC 9457)")
                .addProperty("type", new StringSchema().format("uri").example("about:blank"))
                .addProperty("title", new StringSchema().example("Unprocessable Entity"))
                .addProperty("status", new IntegerSchema().example(422))
                .addProperty("detail", new StringSchema().example("Impossible de louer un véhicule en panne"))
                .addProperty("instance", new StringSchema().format("uri").example("/api/v1/contrats"))
                .addProperty("code", new StringSchema()
                        .description("Type d'erreur : nom de l'exception métier, ou RequeteInvalide, "
                                + "ValidationEchouee, ErreurInterne")
                        .example("VehiculeEnPanneException"))
                .addProperty("erreurs", new MapSchema()
                        .additionalProperties(new StringSchema())
                        .description("Erreurs par champ (uniquement pour code = ValidationEchouee)")
                        .example(Map.of("dateNaissance", "must not be null")));
    }

    private static ApiResponse erreur(String description) {
        return new ApiResponse()
                .description(description)
                .content(new Content().addMediaType(PROBLEM_JSON,
                        new MediaType().schema(new Schema<>().$ref("#/components/schemas/ProblemDetail"))));
    }
}
