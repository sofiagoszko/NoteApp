package com.hirelens.noteapp.dto;

import com.hirelens.noteapp.models.FieldLimits;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserDTOPass {

    /** Obligatoria al cambiar la contraseña propia; un admin que cambia la de otro usuario la omite. */
    private String currentPassword;
    
    @NotBlank(message = "Password requerida")
    @Size(min = FieldLimits.PASSWORD_MIN, max = FieldLimits.PASSWORD_MAX,
            message = "La contraseña debe tener entre {min} y {max} caracteres")
    private String password;
    @NotBlank(message = "Confirmación de password requerida")
    private String passwordConfirm;

}
