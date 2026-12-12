package ch.admin.bazg.prezius.billing.config;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;
import ch.admin.bazg.prezius.common.exceptions.PreziusNotFoundException;
import ch.admin.bit.jeap.starter.application.web.FrontendRouteRedirectExceptionHandler;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.io.IOException;

@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler extends FrontendRouteRedirectExceptionHandler {

    private static final String REST_CALL_EXCEPTION_MESSAGE = "REST call error: ";

    @ExceptionHandler(value = {EntityNotFoundException.class})
    public ResponseEntity<Object> handleEntityNotFoundException(final EntityNotFoundException exception) {
        log.info(REST_CALL_EXCEPTION_MESSAGE, exception);
        return ResponseEntity.notFound().build();
    }

    @ExceptionHandler(IOException.class)
    public ResponseEntity<Void> handleIoException(final IOException exception) {
        log.error(REST_CALL_EXCEPTION_MESSAGE, exception);
        return ResponseEntity.internalServerError().build();
    }

    @ExceptionHandler(value = {AccessDeniedException.class})
    public ResponseEntity<Object> handleAccessDeniedException(final AccessDeniedException exception) {
        log.error(REST_CALL_EXCEPTION_MESSAGE, exception);
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(exception.getMessage());
    }

    @ExceptionHandler(value = {Exception.class})
    public ResponseEntity<Object> handleException(final Exception exception) {
        log.error(REST_CALL_EXCEPTION_MESSAGE, exception);
        return ResponseEntity.internalServerError().body(exception.getMessage());
    }

    @ExceptionHandler(PreziusNotFoundException.class)
    public ResponseEntity<Object> handlePreziusNotFoundException(final PreziusNotFoundException preziusNotFoundException) {
        log.info(REST_CALL_EXCEPTION_MESSAGE, preziusNotFoundException);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(preziusNotFoundException.getMessage());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Object> handleConstraintViolationException(final ConstraintViolationException constraintViolationException) {
        log.info(REST_CALL_EXCEPTION_MESSAGE, constraintViolationException);
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(constraintViolationException.getMessage());
    }

    @ExceptionHandler({PreziusBusinessLogicException.class, OptimisticLockingFailureException.class})
    public ResponseEntity<Object> handleConflictException(final RuntimeException exception) {
        log.info(REST_CALL_EXCEPTION_MESSAGE, exception);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(exception.getMessage());
    }
}
