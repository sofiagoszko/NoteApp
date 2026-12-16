package com.hirelens.noteapp.services;

import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.hirelens.noteapp.dto.NoteDTOEdit;
import com.hirelens.noteapp.dto.NoteDTONew;
import com.hirelens.noteapp.exceptions.ResourceNotFoundException;
import com.hirelens.noteapp.models.Note;
import com.hirelens.noteapp.models.User;
import com.hirelens.noteapp.repositories.NoteRepository;

/** Toda operación sobre una nota recibe el dueño: una nota ajena se trata igual que una inexistente. */
@Service
public class NoteService {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "createdAt", "id");

    private final NoteRepository noteRepository;
    private final UserService userService;

    public NoteService(NoteRepository noteRepository, UserService userService) {
        this.noteRepository = noteRepository;
        this.userService = userService;
    }

    public Note createNote(Long userId, NoteDTONew noteDTO) {
        User user = userService.getUserById(userId);

        Note note = new Note();
        note.setTitle(noteDTO.getTitle());
        note.setContent(noteDTO.getContent());
        note.setCreatedAt(LocalDateTime.now());
        note.setActive(true);
        note.setUser(user);

        return noteRepository.save(note);
    }

    public Note editNote(Long noteId, Long userId, NoteDTOEdit noteDTO) {
        Note note = getNoteForUser(noteId, userId);
        note.setTitle(noteDTO.getTitle());
        note.setContent(noteDTO.getContent());
        note.setUpdatedAt(LocalDateTime.now());
        return noteRepository.save(note);
    }

    public Note toggleActive(Long noteId, Long userId) {
        Note note = getNoteForUser(noteId, userId);
        note.setActive(!note.isActive());
        return noteRepository.save(note);
    }

    public Note deleteNote(Long noteId, Long userId) {
        Note note = getNoteForUser(noteId, userId);
        noteRepository.delete(note);
        return note;
    }

    public Note getNoteForUser(Long noteId, Long userId) {
        return noteRepository.findByIdAndUserId(noteId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Nota no encontrada"));
    }

    /** @param active filtra por estado; {@code null} devuelve todas las notas del usuario */
    public Page<Note> getNotesByUser(Long userId, Boolean active, Pageable pageable) {
        userService.getUserById(userId);
        Pageable sorted = newestFirst(pageable);
        return active == null
                ? noteRepository.findByUserId(userId, sorted)
                : noteRepository.findByUserIdAndActive(userId, active, sorted);
    }

    public Page<Note> getAllNotes(Pageable pageable) {
        return noteRepository.findAll(newestFirst(pageable));
    }

    /** El orden lo fija el servidor: se descarta el {@code sort} del cliente, que admitiría campos arbitrarios. */
    private static Pageable newestFirst(Pageable pageable) {
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), NEWEST_FIRST);
    }
}
