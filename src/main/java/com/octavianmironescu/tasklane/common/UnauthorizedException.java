package com.octavianmironescu.tasklane.common;

/** 401: wrong credentials. */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
