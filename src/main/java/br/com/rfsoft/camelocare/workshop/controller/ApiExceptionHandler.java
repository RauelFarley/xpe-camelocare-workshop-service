package br.com.rfsoft.camelocare.workshop.controller;

import br.com.rfsoft.camelocare.workshop.exception.BusinessValidationException;
import br.com.rfsoft.camelocare.workshop.exception.DuplicateResourceException;
import br.com.rfsoft.camelocare.workshop.exception.ResourceNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.sql.SQLException;
import java.util.List;
import java.util.stream.Stream;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    ProblemDetail notFound(ResourceNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(DuplicateResourceException.class)
    ProblemDetail duplicate() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Já existe um registro com os dados informados.");
    }

    @ExceptionHandler(BusinessValidationException.class)
    ProblemDetail invalidBusinessData(BusinessValidationException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail invalidFields(MethodArgumentNotValidException exception) {
        return invalidFields(exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField()).toList());
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    ProblemDetail invalidMethodArguments(HandlerMethodValidationException exception) {
        return invalidFields(exception.getParameterValidationResults().stream().flatMap(result -> {
            if (result instanceof ParameterErrors errors && errors.hasFieldErrors()) {
                return errors.getFieldErrors().stream().map(error -> error.getField());
            }
            return Stream.of(result.getMethodParameter().getParameterName());
        }).toList());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail unreadableBody() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Corpo JSON inválido ou incompatível.");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ProblemDetail invalidParameter() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Parâmetro com formato inválido.");
    }

    @ExceptionHandler({DataIntegrityViolationException.class, TransactionSystemException.class})
    ProblemDetail persistenceFailure(RuntimeException exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sql && "23505".equals(sql.getSQLState())) {
                return duplicate();
            }
        }
        throw exception;
    }

    private ProblemDetail invalidFields(List<String> fields) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Campos inválidos.");
        problem.setProperty("fields", fields.stream().distinct().sorted().toList());
        return problem;
    }
}
