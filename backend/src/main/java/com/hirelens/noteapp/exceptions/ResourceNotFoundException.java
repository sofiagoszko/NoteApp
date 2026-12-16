package com.hirelens.noteapp.exceptions;

/** El recurso no existe o no pertenece al usuario (404). El mensaje llega al cliente. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
