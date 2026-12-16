package com.octavianmironescu.tasklane.common;

/** 403: the caller can see the resource but their role does not allow this action. */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
