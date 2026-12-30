package tn.tp.dev.client_service;

import io.grpc.StatusRuntimeException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

/**
 * Gestionnaire global d'erreurs gRPC pour client-service.
 * Convertit les erreurs gRPC provenant de artifact-service en codes HTTP (404, 409, 503).
 */
@RestControllerAdvice
public class GrpcErrorHandler {
    @ExceptionHandler(StatusRuntimeException.class)
    public ProblemDetail handle(StatusRuntimeException e) {
        HttpStatus status = switch (e.getStatus().getCode()) {
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case FAILED_PRECONDITION -> HttpStatus.CONFLICT;
            default -> HttpStatus.SERVICE_UNAVAILABLE;
        };
        return ProblemDetail.forStatusAndDetail(status, e.getStatus().getDescription());
    }
}
