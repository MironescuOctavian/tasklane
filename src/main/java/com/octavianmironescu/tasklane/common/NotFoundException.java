package com.octavianmironescu.tasklane.common;

/** 404. Also used for resources the caller may not see, so their existence is not leaked. */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
