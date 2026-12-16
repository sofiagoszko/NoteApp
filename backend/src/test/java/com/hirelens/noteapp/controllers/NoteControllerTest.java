package com.hirelens.noteapp.controllers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import com.hirelens.noteapp.exceptions.BusinessException;
import com.hirelens.noteapp.exceptions.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.hirelens.noteapp.dto.NoteDTOEdit;
import com.hirelens.noteapp.dto.NoteDTONew;
import com.hirelens.noteapp.enums.Role;
import com.hirelens.noteapp.models.Note;
import com.hirelens.noteapp.models.User;
import com.hirelens.noteapp.services.NoteService;

@SpringBootTest
@AutoConfigureMockMvc
class NoteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NoteService noteService;

    /** Token de un usuario autenticado: subject = id, authority = ROLE_<role>. */
    private static JwtRequestPostProcessor asUser(long userId, String role) {
        return jwt()
                .jwt(builder -> builder.subject(String.valueOf(userId)).claim("role", role))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private static JwtRequestPostProcessor asUser(long userId) {
        return asUser(userId, "USER");
    }

    @Test
    void getAllNotesReturnsNotesForAdmin() throws Exception {
        Note note = new Note(10L, "Titulo", "Contenido", null, null, true, null);

        when(noteService.getAllNotes(any())).thenReturn(new PageImpl<>(List.of(note)));

        mockMvc.perform(get("/api/notes/users").with(asUser(99L, "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(10))
                .andExpect(jsonPath("$.content[0].title").value("Titulo"))
                .andExpect(jsonPath("$.content[0].content").value("Contenido"))
                .andExpect(jsonPath("$.content[0].active").value(true));

        verify(noteService).getAllNotes(any());
    }

    @Test
    void getAllNotesReturnsForbiddenForNonAdmin() throws Exception {
        mockMvc.perform(get("/api/notes/users").with(asUser(1L, "USER")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Acceso denegado"));

        verify(noteService, never()).getAllNotes(any());
    }

    @Test
    void getAllNotesReturnsUnauthorizedWithoutToken() throws Exception {
        mockMvc.perform(get("/api/notes/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));

        verify(noteService, never()).getAllNotes(any());
    }

    @Test
    void getNotesReturnsActiveNotesForUser() throws Exception {
        User user = new User(1L, "natalia", "natalia@mail.com", "encoded", Role.USER, List.of());
        Note note = new Note(10L, "Titulo", "Contenido", null, null, true, user);

        when(noteService.getNotesByUser(eq(1L), eq(true), any())).thenReturn(new PageImpl<>(List.of(note)));

        mockMvc.perform(get("/api/notes/users/1/active").param("active", "true").with(asUser(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(10))
                .andExpect(jsonPath("$.content[0].active").value(true));

        verify(noteService).getNotesByUser(eq(1L), eq(true), any());
    }

    @Test
    void getNotesReturnsAllUserNotesWhenActiveParamIsMissing() throws Exception {
        User user = new User(1L, "natalia", "natalia@mail.com", "encoded", Role.USER, List.of());
        Note note = new Note(10L, "Titulo", "Contenido", null, null, true, user);

        when(noteService.getNotesByUser(eq(1L), isNull(), any())).thenReturn(new PageImpl<>(List.of(note)));

        mockMvc.perform(get("/api/notes/users/1/active").with(asUser(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(10));

        verify(noteService).getNotesByUser(eq(1L), isNull(), any());
    }

    @Test
    void getNotesReturnsNotFoundWhenUserDoesNotExist() throws Exception {
        when(noteService.getNotesByUser(eq(99L), any(), any()))
                .thenThrow(new ResourceNotFoundException("Usuario no encontrado"));

        mockMvc.perform(get("/api/notes/users/99/active").with(asUser(99L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Usuario no encontrado"));
    }

    @Test
    void getNotesReturnsForbiddenWhenAccessingAnotherUsersPath() throws Exception {
        mockMvc.perform(get("/api/notes/users/1/active").with(asUser(2L)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Acceso denegado"));

        verify(noteService, never()).getNotesByUser(any(), any(), any());
    }

    @Test
    void getNoteByIdReturnsNoteForUser() throws Exception {
        User user = new User(1L, "natalia", "natalia@mail.com", "encoded", Role.USER, List.of());
        Note note = new Note(10L, "Titulo", "Contenido", null, null, true, user);

        when(noteService.getNoteForUser(10L, 1L)).thenReturn(note);

        mockMvc.perform(get("/api/notes/users/1/notes/10").with(asUser(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.title").value("Titulo"));

        verify(noteService).getNoteForUser(10L, 1L);
    }

    @Test
    void getNoteByIdReturnsNotFoundWhenNoteDoesNotBelongToUser() throws Exception {
        when(noteService.getNoteForUser(99L, 1L)).thenThrow(new ResourceNotFoundException("Nota no encontrada"));

        mockMvc.perform(get("/api/notes/users/1/notes/99").with(asUser(1L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Nota no encontrada"));
    }

    @Test
    void getNoteByIdReturnsForbiddenWhenRequesterCannotAccessUserPath() throws Exception {
        mockMvc.perform(get("/api/notes/users/1/notes/10").with(asUser(2L)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Acceso denegado"));

        verify(noteService, never()).getNoteForUser(any(), any());
    }

    @Test
    void createNoteReturnsCreatedNote() throws Exception {
        User user = new User(1L, "natalia", "natalia@mail.com", "encoded", Role.USER, List.of());
        Note createdNote = new Note(10L, "Titulo", "Contenido", null, null, true, user);

        when(noteService.createNote(eq(1L), any(NoteDTONew.class))).thenReturn(createdNote);

        mockMvc.perform(post("/api/notes/users/1/notes")
                        .with(asUser(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Titulo",
                                  "content": "Contenido"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.title").value("Titulo"))
                .andExpect(jsonPath("$.content").value("Contenido"));

        ArgumentCaptor<NoteDTONew> noteCaptor = ArgumentCaptor.forClass(NoteDTONew.class);
        verify(noteService).createNote(eq(1L), noteCaptor.capture());
        assertThat(noteCaptor.getValue().getTitle()).isEqualTo("Titulo");
        assertThat(noteCaptor.getValue().getContent()).isEqualTo("Contenido");
    }

    @Test
    void createNoteReturnsBadRequestWhenBodyIsInvalid() throws Exception {
        mockMvc.perform(post("/api/notes/users/1/notes")
                        .with(asUser(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "",
                                  "content": ""
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(noteService, never()).createNote(any(), any());
    }

    @Test
    void createNoteReturnsForbiddenWhenRequesterCannotAccessUserPath() throws Exception {
        mockMvc.perform(post("/api/notes/users/1/notes")
                        .with(asUser(2L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Titulo",
                                  "content": "Contenido"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Acceso denegado"));

        verify(noteService, never()).createNote(any(), any());
    }

    @Test
    void editNoteReturnsOkWhenNoteExistsAndRequesterCanAccess() throws Exception {
        User user = new User(1L, "natalia", "natalia@mail.com", "encoded", Role.USER, List.of());
        Note note = new Note(10L, "Nuevo", "Contenido nuevo", null, null, true, user);

        when(noteService.editNote(eq(10L), eq(1L), any())).thenReturn(note);

        mockMvc.perform(put("/api/notes/users/1/notes/10")
                        .with(asUser(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Nuevo",
                                  "content": "Contenido nuevo"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Nota actualizada"))
                .andExpect(jsonPath("$.data.title").value("Nuevo"))
                .andExpect(jsonPath("$.data.content").value("Contenido nuevo"));

        ArgumentCaptor<NoteDTOEdit> noteCaptor = ArgumentCaptor.forClass(NoteDTOEdit.class);
        verify(noteService).editNote(eq(10L), eq(1L), noteCaptor.capture());
        assertThat(noteCaptor.getValue().getTitle()).isEqualTo("Nuevo");
        assertThat(noteCaptor.getValue().getContent()).isEqualTo("Contenido nuevo");
    }

    @Test
    void editNoteReturnsNotFoundWhenNoteDoesNotBelongToUser() throws Exception {
        when(noteService.editNote(eq(10L), eq(1L), any()))
                .thenThrow(new ResourceNotFoundException("Nota no encontrada"));

        mockMvc.perform(put("/api/notes/users/1/notes/10")
                        .with(asUser(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Nuevo",
                                  "content": "Contenido nuevo"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Nota no encontrada"));
    }

    @Test
    void editNoteReturnsBadRequestWhenServiceRejectsEdit() throws Exception {
        when(noteService.editNote(any(), any(), any())).thenThrow(new BusinessException("Edición rechazada"));

        mockMvc.perform(put("/api/notes/users/1/notes/10")
                        .with(asUser(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Nuevo",
                                  "content": "Contenido nuevo"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void toggleActiveReturnsOkWhenNoteExistsAndRequesterCanAccess() throws Exception {
        User user = new User(1L, "natalia", "natalia@mail.com", "encoded", Role.USER, List.of());
        Note note = new Note(10L, "Titulo", "Contenido", null, null, true, user);

        when(noteService.toggleActive(10L, 1L)).thenReturn(note);

        mockMvc.perform(patch("/api/notes/users/1/notes/10/toggle-active").with(asUser(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("estado de la nota actualizado"));

        verify(noteService).toggleActive(10L, 1L);
    }

    @Test
    void deleteNoteReturnsOkWhenNoteExistsAndRequesterCanAccess() throws Exception {
        User user = new User(1L, "natalia", "natalia@mail.com", "encoded", Role.USER, List.of());
        Note note = new Note(10L, "Titulo", "Contenido", null, null, true, user);

        when(noteService.deleteNote(10L, 1L)).thenReturn(note);

        mockMvc.perform(delete("/api/notes/users/1/notes/10").with(asUser(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Nota eliminada"));

        verify(noteService).deleteNote(10L, 1L);
    }
}
