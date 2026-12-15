package com.hirelens.noteapp.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.hirelens.noteapp.enums.Role;
import com.hirelens.noteapp.models.Note;
import com.hirelens.noteapp.models.User;
import com.hirelens.noteapp.repositories.NoteRepository;
import com.hirelens.noteapp.repositories.UserRepository;
import com.hirelens.noteapp.security.JwtService;

@SpringBootTest
@AutoConfigureMockMvc
class BackendIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NoteRepository noteRepository;

    @Autowired
    private JwtService jwtService;

    @BeforeEach
    void cleanDatabase() {
        noteRepository.deleteAll();
        userRepository.deleteAll();
    }

    private String bearer(User user) {
        return "Bearer " + jwtService.generateToken(user);
    }

    @Test
    void registerUserPersistsUserAndReturnsCreatedResponse() throws Exception {
        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nickname": "natalia",
                                  "email": "natalia@mail.com",
                                  "password": "secret12",
                                  "passwordConfirm": "secret12"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(cookie().exists("noteapp_test_token"))
                .andExpect(jsonPath("$.user.nickname").value("natalia"))
                .andExpect(jsonPath("$.user.email").value("natalia@mail.com"));

        User persistedUser = userRepository.findByEmail("natalia@mail.com").orElseThrow();
        assertThat(persistedUser.getNickname()).isEqualTo("natalia");
        assertThat(persistedUser.getRole()).isEqualTo(Role.USER);
        assertThat(persistedUser.getPassword()).isNotEqualTo("secret12");
    }

    @Test
    void loginUsesPersistedUserForSuccessAndInvalidCredentials() throws Exception {
        registerUser("natalia", "natalia@mail.com", "secret12");

        mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "natalia@mail.com",
                                  "password": "secret12"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(cookie().exists("noteapp_test_token"))
                .andExpect(jsonPath("$.user.nickname").value("natalia"))
                .andExpect(jsonPath("$.user.email").value("natalia@mail.com"))
                .andExpect(jsonPath("$.user.role").value("USER"));

        mockMvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "natalia@mail.com",
                                  "password": "wrong"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Credenciales inválidas"));
    }

    @Test
    void noteFlowCreatesListsEditsAndTogglesPersistedNote() throws Exception {
        User user = registerUser("natalia", "natalia@mail.com", "secret12");

        mockMvc.perform(post("/api/notes/users/{userId}/notes", user.getId())
                        .header("Authorization", bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Titulo inicial",
                                  "content": "Contenido inicial"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Titulo inicial"))
                .andExpect(jsonPath("$.content").value("Contenido inicial"))
                .andExpect(jsonPath("$.active").value(true));

        List<Note> persistedNotes = noteRepository.findByUserId(user.getId(), Pageable.unpaged()).getContent();
        assertThat(persistedNotes).hasSize(1);
        Note note = persistedNotes.get(0);
        assertThat(note.getCreatedAt()).isNotNull();

        mockMvc.perform(get("/api/notes/users/{userId}/active", user.getId())
                        .param("active", "true")
                        .header("Authorization", bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(note.getId()))
                .andExpect(jsonPath("$.content[0].title").value("Titulo inicial"));

        mockMvc.perform(put("/api/notes/users/{userId}/notes/{noteId}", user.getId(), note.getId())
                        .header("Authorization", bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Titulo editado",
                                  "content": "Contenido editado"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Nota actualizada"));

        Note editedNote = noteRepository.findById(note.getId()).orElseThrow();
        assertThat(editedNote.getTitle()).isEqualTo("Titulo editado");
        assertThat(editedNote.getContent()).isEqualTo("Contenido editado");
        assertThat(editedNote.getUpdatedAt()).isNotNull();

        mockMvc.perform(patch("/api/notes/users/{userId}/notes/{noteId}/toggle-active", user.getId(), note.getId())
                        .header("Authorization", bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("estado de la nota actualizado"));

        assertThat(noteRepository.findById(note.getId()).orElseThrow().isActive()).isFalse();

        mockMvc.perform(get("/api/notes/users/{userId}/active", user.getId())
                        .param("active", "false")
                        .header("Authorization", bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(note.getId()))
                .andExpect(jsonPath("$.content[0].active").value(false));
    }

    @Test
    void nonOwnerCannotAccessNotesThroughAnotherUsersPath() throws Exception {
        User owner = registerUser("owner", "owner@mail.com", "secret12");
        User requester = registerUser("requester", "requester@mail.com", "secret12");
        Note note = createNote(owner, "Privada", "Contenido privado");

        mockMvc.perform(get("/api/notes/users/{userId}/notes/{noteId}", owner.getId(), note.getId())
                        .header("Authorization", bearer(requester)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Acceso denegado"));
    }

    @Test
    void nonOwnerCannotOperateOwnedNoteUsingOwnPath() throws Exception {
        User owner = registerUser("owner", "owner@mail.com", "secret12");
        User requester = registerUser("requester", "requester@mail.com", "secret12");
        Note note = createNote(owner, "Privada", "Contenido privado");

        // El path apunta al propio usuario (pasa @PreAuthorize) pero la nota es de otro dueño:
        // NoteService.getNoteForUser filtra por dueño y la request termina en 404.
        mockMvc.perform(get("/api/notes/users/{userId}/notes/{noteId}", requester.getId(), note.getId())
                        .header("Authorization", bearer(requester)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Nota no encontrada"));

        mockMvc.perform(put("/api/notes/users/{userId}/notes/{noteId}", requester.getId(), note.getId())
                        .header("Authorization", bearer(requester))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Intento editado",
                                  "content": "Intento editar nota ajena"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Nota no encontrada"));

        mockMvc.perform(delete("/api/notes/users/{userId}/notes/{noteId}", requester.getId(), note.getId())
                        .header("Authorization", bearer(requester)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Nota no encontrada"));

        Note persistedNote = noteRepository.findById(note.getId()).orElseThrow();
        assertThat(persistedNote.getTitle()).isEqualTo("Privada");
        assertThat(persistedNote.getContent()).isEqualTo("Contenido privado");
    }

    @Test
    void listingIsPagedNewestFirstAndCapsPageSize() throws Exception {
        User user = registerUser("natalia", "natalia@mail.com", "secret12");
        for (int i = 1; i <= 13; i++) {
            createNote(user, "Nota " + i, "Contenido");
        }

        mockMvc.perform(get("/api/notes/users/{userId}/active", user.getId()).param("active", "true")
                        .header("Authorization", bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(12))
                .andExpect(jsonPath("$.content[0].title").value("Nota 13"))
                .andExpect(jsonPath("$.totalElements").value(13))
                .andExpect(jsonPath("$.totalPages").value(2));

        mockMvc.perform(get("/api/notes/users/{userId}/active", user.getId()).param("size", "9999")
                        .header("Authorization", bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(50));
    }

    @Test
    void userDetailExposesOnlyPublicFieldsAndAccountCanBeDeleted() throws Exception {
        User user = registerUser("natalia", "natalia@mail.com", "secret12");
        createNote(user, "Titulo", "Contenido");

        mockMvc.perform(get("/api/users/{id}", user.getId()).header("Authorization", bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("natalia@mail.com"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.notes").doesNotExist());

        mockMvc.perform(delete("/api/users/{id}", user.getId()).header("Authorization", bearer(user)))
                .andExpect(status().isNoContent());
        assertThat(noteRepository.count()).isZero();
    }

    private User registerUser(String nickname, String email, String password) throws Exception {
        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nickname": "%s",
                                  "email": "%s",
                                  "password": "%s",
                                  "passwordConfirm": "%s"
                                }
                                """.formatted(nickname, email, password, password)))
                .andExpect(status().isCreated());

        return userRepository.findByEmail(email).orElseThrow();
    }

    private Note createNote(User user, String title, String content) throws Exception {
        mockMvc.perform(post("/api/notes/users/{userId}/notes", user.getId())
                        .header("Authorization", bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "%s",
                                  "content": "%s"
                                }
                                """.formatted(title, content)))
                .andExpect(status().isCreated());

        return noteRepository.findByUserId(user.getId(), Pageable.unpaged()).getContent().get(0);
    }
}
