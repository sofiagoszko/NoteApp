package com.hirelens.noteapp.dto;

import com.hirelens.noteapp.models.FieldLimits;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserDTOEdit {
    
    @NotBlank(message = "Nickname requerido")
    @Size(max = FieldLimits.NICKNAME_MAX, message = "El nickname no puede exceder los {max} caracteres")
    private String nickname;

    @NotBlank(message = "Email requerido")
    @Email(message = "Email inválido")
    @Size(max = FieldLimits.EMAIL_MAX, message = "El email no puede exceder los {max} caracteres")
    private String email;
    
}
