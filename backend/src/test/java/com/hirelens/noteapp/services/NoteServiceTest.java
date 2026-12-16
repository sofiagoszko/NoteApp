package com.hirelens.noteapp.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.hirelens.noteapp.dto.NoteDTOEdit;
import com.hirelens.noteapp.dto.NoteDTONew;
import com.hirelens.noteapp.enums.Role;
import com.hirelens.noteapp.exceptions.ResourceNotFoundException;
import com.hirelens.noteapp.models.Note;
import com.hirelens.noteapp.models.User;
import com.hirelens.noteapp.repositories.NoteRepository;

@ExtendWith(MockitoExtension.class)
class NoteServiceTest {

    @Mock
    private NoteRepository noteRepository;

    @Mock
    private UserService userService;

    @InjectMocks
    private NoteService noteService;

    @Test
    void createNoteCreatesActiveNoteForUser() {
        User user = new User(1L, "natalia", "natalia@mail.com", "encoded", Role.USER, List.of());
        NoteDTONew noteDTO = new NoteDTONew("Titulo", "Contenido");
        Note savedNote = new Note(10L, "Titulo", "Contenido", null, null, true, user);

        when(userService.getUserById(1L)).thenReturn(user);
        when(noteRepository.save(any(Note.class))).thenReturn(savedNote);

        Note result = noteService.createNote(1L, noteDTO);

        ArgumentCaptor<Note> noteCaptor = ArgumentCaptor.forClass(Note.class);
        verify(noteRepository).save(noteCaptor.capture());
        Note noteToSave = noteCaptor.getValue();

        assertThat(noteToSave.getTitle()).isEqualTo("Titulo");
        assertThat(noteToSave.getContent()).isEqualTo("Contenido");
        assertThat(noteToSave.getCreatedAt()).isNotNull();
        assertThat(noteToSave.isActive()).isTrue();
        assertThat(noteToSave.getUser()).isSameAs(user);
        assertThat(result).isSameAs(savedNote);
    }

    @Test
    void editNoteUpdatesExistingNote() {
        Note existingNote = new Note(10L, "Viejo", "Contenido viejo", null, null, true, null);
        NoteDTOEdit noteDTO = new NoteDTOEdit("Nuevo", "Contenido nuevo");

        when(noteRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(existingNote));

        noteService.editNote(10L, 1L, noteDTO);

        assertThat(existingNote.getTitle()).isEqualTo("Nuevo");
        assertThat(existingNote.getContent()).isEqualTo("Contenido nuevo");
        assertThat(existingNote.getUpdatedAt()).isNotNull();
        verify(noteRepository).save(existingNote);
    }

    @Test
    void editNoteThrowsWhenNoteDoesNotExist() {
        NoteDTOEdit noteDTO = new NoteDTOEdit("Nuevo", "Contenido nuevo");

        when(noteRepository.findByIdAndUserId(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> noteService.editNote(99L, 1L, noteDTO))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Nota no encontrada");

        verify(noteRepository, never()).save(any());
    }

    @Test
    void editStatusNoteArchivesActiveNote() {
        Note existingNote = new Note(10L, "Titulo", "Contenido", null, null, true, null);

        when(noteRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(existingNote));

        noteService.toggleActive(10L, 1L);

        assertThat(existingNote.isActive()).isFalse();
        verify(noteRepository).save(existingNote);
    }

    @Test
    void editStatusNoteRestoresArchivedNote() {
        Note existingNote = new Note(10L, "Titulo", "Contenido", null, null, false, null);

        when(noteRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(existingNote));

        noteService.toggleActive(10L, 1L);

        assertThat(existingNote.isActive()).isTrue();
        verify(noteRepository).save(existingNote);
    }

    @Test
    void editStatusNoteThrowsWhenNoteDoesNotExist() {
        when(noteRepository.findByIdAndUserId(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> noteService.toggleActive(99L, 1L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Nota no encontrada");

        verify(noteRepository, never()).save(any());
    }

    @Test
    void listingIgnoresClientSortAndFiltersByState() {
        Pageable requested = PageRequest.of(2, 5, Sort.by("user.password"));
        Pageable expected = PageRequest.of(2, 5, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        Page<Note> notes = new PageImpl<>(List.of(new Note()));

        when(noteRepository.findByUserIdAndActive(1L, true, expected)).thenReturn(notes);
        when(noteRepository.findByUserId(1L, expected)).thenReturn(notes);

        assertThat(noteService.getNotesByUser(1L, true, requested)).isSameAs(notes);
        assertThat(noteService.getNotesByUser(1L, null, requested)).isSameAs(notes);
    }

    @Test
    void deleteNoteDeletesOwnedNote() {
        Note note = new Note(10L, "Titulo", "Contenido", null, null, true, null);
        when(noteRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(note));

        noteService.deleteNote(10L, 1L);

        verify(noteRepository).delete(note);
    }

    @Test
    void deleteNoteRejectsNoteOfAnotherUser() {
        when(noteRepository.findByIdAndUserId(10L, 2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> noteService.deleteNote(10L, 2L)).isInstanceOf(ResourceNotFoundException.class);

        verify(noteRepository, never()).delete(any());
    }
}
