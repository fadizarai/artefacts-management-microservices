package tn.tp.dev.review_service;

import io.grpc.StatusRuntimeException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

/**
 * Gestionnaire global d'erreurs gRPC pour review-service.
 * Convertit les exceptions gRPC (StatusRuntimeException) en reponses HTTP claires.
 */
@RestControllerAdvice
public class GrpcErrorHandler {
    @ExceptionHandler(StatusRuntimeException.class)
    public ProblemDetail handle(StatusRuntimeException e) {
        // Traduit le code gRPC en code HTTP correspondant
        HttpStatus status = switch (e.getStatus().getCode()) {
            case NOT_FOUND -> HttpStatus.NOT_FOUND;             // 404
            case FAILED_PRECONDITION -> HttpStatus.CONFLICT;    // 409
            default -> HttpStatus.SERVICE_UNAVAILABLE;          // 503 si artifact-service est indisponible
        };
        return ProblemDetail.forStatusAndDetail(status, e.getStatus().getDescription());
    }
}
