package com.vishal.nexus.exceptions;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Base class for all domain exceptions; carries an HTTP status and a stable error code. */
@Getter
public class NexusException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public NexusException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }
}
