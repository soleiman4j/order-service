package io.github.mpsk.orderservice.infrastructure.adapter.in.web.exception;

import io.github.mpsk.orderservice.application.exception.AlreadyExistsException;
import io.github.mpsk.orderservice.application.exception.IdempotencyConflictException;
import io.github.mpsk.orderservice.application.exception.NotFoundException;
import io.github.mpsk.orderservice.domain.exception.DomainException;
import io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.exception.PersistenceException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(PersistenceException.class)
    public ResponseEntity<ProblemDetail> handlePersistenceException(
            PersistenceException ex,
            HttpServletRequest request) {
        logger.error("Persistence error occurred", ex);

        return problemResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Internal Server Error",
                "An unexpected error occurred.",
                ex.getCode(),
                request
        );
    }

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ProblemDetail> handleDomainException(DomainException ex, HttpServletRequest request) {
        return problemResponse(
                HttpStatus.BAD_REQUEST,
                "Bad Request",
                "The request is invalid.",
                ex.getCode(),
                request
        );
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ProblemDetail> handleNotFoundException(NotFoundException ex, HttpServletRequest request) {
        return problemResponse(
                HttpStatus.NOT_FOUND,
                "Not Found",
                ex.getDetail(),
                ex.getCode(),
                request
        );
    }

    @ExceptionHandler(AlreadyExistsException.class)
    public ResponseEntity<ProblemDetail> handleAlreadyExistsException(AlreadyExistsException ex, HttpServletRequest request) {
        return problemResponse(
                HttpStatus.CONFLICT,
                "Conflict",
                ex.getDetail(),
                ex.getCode(),
                request
        );
    }

    @ExceptionHandler(IdempotencyConflictException.class)
    public ResponseEntity<ProblemDetail> handleIdempotencyConflictException(IdempotencyConflictException ex, HttpServletRequest request) {
        return problemResponse(
                HttpStatus.CONFLICT,
                "Conflict",
                ex.getDetail(),
                ex.getCode(),
                request
        );
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {
        ProblemDetail problem = createProblem(
                HttpStatus.BAD_REQUEST,
                "Bad Request",
                "The request body is missing or invalid.",
                "INVALID_REQUEST_BODY"
        );

        return handleExceptionInternal(
                ex,
                problem,
                headers,
                HttpStatus.BAD_REQUEST,
                request
        );
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {
        ProblemDetail problem = createProblem(
                HttpStatus.BAD_REQUEST,
                "Bad Request",
                "One or more request parameters have an invalid format.",
                "INVALID_PARAMETER"
        );

        return handleExceptionInternal(
                ex,
                problem,
                headers,
                HttpStatus.BAD_REQUEST,
                request
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpectedException(
            Exception ex,
            HttpServletRequest request
    ) {
        logger.error("Unexpected error occurred", ex);

        return problemResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Internal Server Error",
                "An unexpected error occurred.",
                "INTERNAL_ERROR",
                request
        );
    }

    private ResponseEntity<ProblemDetail> problemResponse(
            HttpStatus status,
            String title,
            String detail,
            String code,
            HttpServletRequest request
    ) {
        ProblemDetail problem = createProblem(
                status, title, detail, code
        );

        problem.setInstance(URI.create(request.getRequestURI()));

        return ResponseEntity.status(status).body(problem);
    }

    private ProblemDetail createProblem(
            HttpStatus status,
            String title,
            String detail,
            String code
    ) {
        ProblemDetail problem =
                ProblemDetail.forStatusAndDetail(status, detail);

        problem.setTitle(title);
        problem.setProperty("code", code);

        return problem;
    }
}
