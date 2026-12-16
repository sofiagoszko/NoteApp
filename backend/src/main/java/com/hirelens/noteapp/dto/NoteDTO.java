package com.hirelens.noteapp.dto;

import java.time.LocalDateTime;

/** Representación pública de una nota. */
public record NoteDTO(Long id, String title, String content, LocalDateTime createdAt, LocalDateTime updatedAt,
                      boolean active) {
}
