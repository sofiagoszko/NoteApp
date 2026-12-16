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
public class NoteDTOEdit {

    @NotBlank(message = "Titulo requerido")
    @Size(max = FieldLimits.NOTE_TITLE_MAX, message = "El título no puede exceder los {max} caracteres")
    private String title;
    
    @NotBlank(message = "Contenido requerido")
    @Size(max = FieldLimits.NOTE_CONTENT_MAX, message = "El contenido no puede exceder los {max} caracteres")
    private String content; 
    
}
