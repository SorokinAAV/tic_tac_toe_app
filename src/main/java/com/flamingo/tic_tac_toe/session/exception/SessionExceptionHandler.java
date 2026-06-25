package com.flamingo.tic_tac_toe.session.exception;

import com.flamingo.tic_tac_toe.session.client.GameEngineClient;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;

@RestControllerAdvice(basePackages = "com.flamingo.tic_tac_toe.session")
public class SessionExceptionHandler {

    @ExceptionHandler(SessionNotFoundException.class)
    public ProblemDetail handleNotFound(SessionNotFoundException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        detail.setType(URI.create("urn:ttt:error:session-not-found"));
        return detail;
    }

    @ExceptionHandler(IllegalStateException.class)
    public ProblemDetail handleIllegalState(IllegalStateException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        detail.setType(URI.create("urn:ttt:error:session-conflict"));
        return detail;
    }

    @ExceptionHandler(GameEngineClient.EngineClientException.class)
    public ProblemDetail handleEngineClient(GameEngineClient.EngineClientException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, ex.getMessage());
        detail.setType(URI.create("urn:ttt:error:engine-unavailable"));
        return detail;
    }
}
