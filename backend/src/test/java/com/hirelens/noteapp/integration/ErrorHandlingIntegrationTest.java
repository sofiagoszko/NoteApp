package com.hirelens.noteapp.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.hirelens.noteapp.dto.UserDTO;
import com.hirelens.noteapp.enums.Role;
import com.hirelens.noteapp.exceptions.GlobalExceptionHandler;
import com.hirelens.noteapp.models.User;
import com.hirelens.noteapp.repositories.NoteRepository;
import com.hirelens.noteapp.repositories.UserRepository;
import com.hirelens.noteapp.security.JwtService;
import com.hirelens.noteapp.services.UserService;

@SpringBootTest
@AutoConfigureMockMvc
class ErrorHandlingIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired UserRepository userRepository;
    @Autowired NoteRepository noteRepository;
    @Autowired UserService userService;
    @Autowired JwtService jwtService;

    private User user;
    private String bearer;

    @BeforeEach
    void setUp() {
        noteRepository.deleteAll();
        userRepository.deleteAll();
        user = userService.createUser(new UserDTO("natalia", "natalia@mail.com", "secret12", "secret12"));
        bearer = "Bearer " + jwtService.generateToken(user);
    }

    private String noteJson(int titleLength, int contentLength) {
        return "{\"title\":\"%s\",\"content\":\"%s\"}".formatted("t".repeat(titleLength), "c".repeat(contentLength));
    }

    @Test
    void acceptsNoteAtMaximumLength() throws Exception {
        mockMvc.perform(post("/api/notes/users/{id}/notes", user.getId()).header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON).content(noteJson(100, 500)))
                .andExpect(status().isCreated());
    }

    @Test
    void rejectsTooLongTitleWithValidationMessage() throws Exception {
        mockMvc.perform(post("/api/notes/users/{id}/notes", user.getId()).header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON).content(noteJson(101, 10)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El título no puede exceder los 100 caracteres"));
    }

    @Test
    void mistypedPathVariableDoesNotLeakJavaTypes() throws Exception {
        mockMvc.perform(get("/api/users/abc").header("Authorization", bearer))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Petición inválida"));
    }

    @Test
    void unknownRouteReturnsEnvelope() throws Exception {
        mockMvc.perform(get("/api/no-existe").header("Authorization", bearer))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void editingMissingUserReturnsNotFound() throws Exception {
        userRepository.deleteAll();
        mockMvc.perform(put("/api/users/{id}", user.getId()).header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON).content("{\"nickname\":\"x\",\"email\":\"x@mail.com\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Usuario no encontrado"));
    }

    @Test
    void databaseRejectsDuplicatedEmail() {
        User duplicated = new User(null, "otra", "natalia@mail.com", "x", Role.USER, null);
        assertThatThrownBy(() -> userRepository.saveAndFlush(duplicated))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void unexpectedErrorsAndSqlAreNotExposed() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        assertThat(handler.handleUnexpected(new IllegalStateException("select * from users")).getBody().getMessage())
                .isEqualTo("Error interno del servidor");
        assertThat(handler.handleDataIntegrity(new DataIntegrityViolationException("insert into users"))
                .getBody().getMessage()).doesNotContain("insert");
    }

    @Test
    void registerRejectsPasswordOver72Bytes() throws Exception {
        String password = "ñ".repeat(40); // 40 caracteres, 80 bytes
        mockMvc.perform(post("/api/users/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nickname\":\"neo\",\"email\":\"neo@mail.com\",\"password\":\"%s\",\"passwordConfirm\":\"%s\"}"
                        .formatted(password, password)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La contraseña es demasiado larga"));
    }
}
