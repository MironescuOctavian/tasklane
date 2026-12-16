package com.octavianmironescu.tasklane.common;

/** 409: duplicate data or a stale version (someone else changed the resource first). */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
