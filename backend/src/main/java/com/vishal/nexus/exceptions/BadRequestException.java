package com.vishal.nexus.exceptions;

import org.springframework.http.HttpStatus;

public class BadRequestException extends NexusException {

    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, "BAD_REQUEST", message);
    }
}
