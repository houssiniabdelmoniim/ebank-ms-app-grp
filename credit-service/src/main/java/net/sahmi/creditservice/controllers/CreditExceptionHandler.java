package net.sahmi.creditservice.controllers;

import net.sahmi.creditservice.exceptions.CreditAlreadyDecidedException;
import net.sahmi.creditservice.exceptions.CreditRequestNotFoundException;
import net.sahmi.creditservice.exceptions.InvalidCreditRequestException;
import net.sahmi.creditservice.exceptions.TelegramLinkException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Le message pour l'utilisateur est dans le champ "detail" de la réponse
@RestControllerAdvice
public class CreditExceptionHandler {

    @ExceptionHandler(InvalidCreditRequestException.class)
    ProblemDetail invalid(InvalidCreditRequestException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(TelegramLinkException.class)
    ProblemDetail linkRefused(TelegramLinkException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail unreadable() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Le contenu de la requête est invalide");
    }

    @ExceptionHandler(CreditRequestNotFoundException.class)
    ProblemDetail notFound(CreditRequestNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(CreditAlreadyDecidedException.class)
    ProblemDetail alreadyDecided(CreditAlreadyDecidedException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    ProblemDetail decidedAtTheSameTime() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "La demande vient d'être traitée par un autre conseiller");
    }

}
