package com.hirelens.noteapp.models;

/** Largos máximos compartidos por las columnas JPA y la validación de los DTOs, para que no se desincronicen. */
public final class FieldLimits {

    public static final int NOTE_TITLE_MAX = 100;
    public static final int NOTE_CONTENT_MAX = 500;

    public static final int NICKNAME_MAX = 50;
    public static final int EMAIL_MAX = 254;

    public static final int PASSWORD_MIN = 8;
    /** BCrypt solo admite 72 bytes: se valida en caracteres en el DTO y en bytes UTF-8 en UserService. */
    public static final int PASSWORD_MAX = 72;

    private FieldLimits() {
    }
}
