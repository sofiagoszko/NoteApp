package com.hirelens.noteapp.exceptions;

/** Regla de negocio incumplida (400). El mensaje llega al cliente: no incluir detalles internos. */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
