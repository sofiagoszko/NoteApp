package com.hirelens.noteapp.mappers;

import org.springframework.stereotype.Component;

import com.hirelens.noteapp.dto.NoteDTO;
import com.hirelens.noteapp.models.Note;

@Component
public class NoteMapper {

    public NoteDTO toDTO(Note note) {
        return new NoteDTO(note.getId(), note.getTitle(), note.getContent(), note.getCreatedAt(),
                note.getUpdatedAt(), note.isActive());
    }
}
