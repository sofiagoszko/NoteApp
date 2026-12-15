package com.hirelens.noteapp.controllers;

import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.hirelens.noteapp.dto.NoteDTO;
import com.hirelens.noteapp.dto.NoteDTOEdit;
import com.hirelens.noteapp.dto.NoteDTONew;
import com.hirelens.noteapp.dto.PageResponse;
import com.hirelens.noteapp.mappers.NoteMapper;
import com.hirelens.noteapp.responses.Response;
import com.hirelens.noteapp.services.NoteService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/notes")
public class NoteController {

    private final NoteService noteService;
    private final NoteMapper noteMapper;

    public NoteController(NoteService noteService, NoteMapper noteMapper) {
        this.noteService = noteService;
        this.noteMapper = noteMapper;
    }

    // GET /api/notes/users?page=0&size=12
    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<NoteDTO> getAllNotes(Pageable pageable) {
        return PageResponse.of(noteService.getAllNotes(pageable), noteMapper::toDTO);
    }

    // GET /api/notes/users/{userId}/active?active=true|false&page=0&size=12
    @GetMapping("/users/{userId}/active")
    @PreAuthorize("@authz.isSelfOrAdmin(#userId, authentication)")
    public PageResponse<NoteDTO> getNotes(@PathVariable Long userId, @RequestParam(required = false) Boolean active,
                                          Pageable pageable) {
        return PageResponse.of(noteService.getNotesByUser(userId, active, pageable), noteMapper::toDTO);
    }

    // GET /api/notes/users/{userId}/notes/{noteId}
    @GetMapping("/users/{userId}/notes/{noteId}")
    @PreAuthorize("@authz.isSelfOrAdmin(#userId, authentication)")
    public NoteDTO getNoteById(@PathVariable Long userId, @PathVariable Long noteId) {
        return noteMapper.toDTO(noteService.getNoteForUser(noteId, userId));
    }

    // POST /api/notes/users/{userId}/notes
    @PostMapping("/users/{userId}/notes")
    @PreAuthorize("@authz.isSelfOrAdmin(#userId, authentication)")
    public ResponseEntity<NoteDTO> createNote(@PathVariable Long userId, @Valid @RequestBody NoteDTONew noteDTO) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(noteMapper.toDTO(noteService.createNote(userId, noteDTO)));
    }

    // PUT /api/notes/users/{userId}/notes/{noteId}
    @PutMapping("/users/{userId}/notes/{noteId}")
    @PreAuthorize("@authz.isSelfOrAdmin(#userId, authentication)")
    public Response<NoteDTO> editNote(@PathVariable Long userId, @PathVariable Long noteId,
                                      @Valid @RequestBody NoteDTOEdit noteDTO) {
        return new Response<>(true, "Nota actualizada",
                noteMapper.toDTO(noteService.editNote(noteId, userId, noteDTO)));
    }

    // PATCH /api/notes/users/{userId}/notes/{noteId}/toggle-active
    @PatchMapping("/users/{userId}/notes/{noteId}/toggle-active")
    @PreAuthorize("@authz.isSelfOrAdmin(#userId, authentication)")
    public Response<NoteDTO> toggleActive(@PathVariable Long userId, @PathVariable Long noteId) {
        return new Response<>(true, "estado de la nota actualizado",
                noteMapper.toDTO(noteService.toggleActive(noteId, userId)));
    }

    // DELETE /api/notes/users/{userId}/notes/{noteId}
    @DeleteMapping("/users/{userId}/notes/{noteId}")
    @PreAuthorize("@authz.isSelfOrAdmin(#userId, authentication)")
    public Response<NoteDTO> deleteNote(@PathVariable Long userId, @PathVariable Long noteId) {
        return new Response<>(true, "Nota eliminada", noteMapper.toDTO(noteService.deleteNote(noteId, userId)));
    }
}
