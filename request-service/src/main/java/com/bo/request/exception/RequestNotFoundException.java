package com.bo.request.exception;

public class RequestNotFoundException extends RuntimeException {

    public RequestNotFoundException(String id) {
        super("Request not found with id: " + id);
    }
}
