package com.hirelens.noteapp.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

import com.hirelens.noteapp.dto.UserDTO;
import com.hirelens.noteapp.models.User;
import com.hirelens.noteapp.repositories.NoteRepository;
import com.hirelens.noteapp.repositories.UserRepository;
import com.hirelens.noteapp.services.UserService;

import jakarta.servlet.http.Cookie;

@SpringBootTest
@AutoConfigureMockMvc
class CookieSessionTest {

    private static final String SESSION = "noteapp_test_token";
    private static final String XSRF = "XSRF-TOKEN";
    private static final String NOTE = "{\"title\":\"Titulo\",\"content\":\"Contenido\"}";

    @Autowired MockMvc mockMvc;
    @Autowired UserRepository userRepository;
    @Autowired NoteRepository noteRepository;
    @Autowired UserService userService;

    private User user;

    @BeforeEach
    void setUp() {
        noteRepository.deleteAll();
        userRepository.deleteAll();
        user = userService.createUser(new UserDTO("neo", "neo@x.com", "secret12", "secret12"));
    }

    private MockHttpServletResponse login(String ip, Cookie... cookies) throws Exception {
        var request = post("/api/users/login").header("X-Real-IP", ip).contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"neo@x.com\",\"password\":\"secret12\"}");
        if (cookies.length > 0) {
            request.cookie(cookies);
        }
        return mockMvc.perform(request).andExpect(status().isOk())
                .andExpect(jsonPath("$.token").doesNotExist())
                .andReturn().getResponse();
    }

    @Test
    void loginSetsHardenedCookieThatAuthenticatesRequests() throws Exception {
        MockHttpServletResponse login = login("10.1.0.1");

        assertThat(login.getHeaders(HttpHeaders.SET_COOKIE)).anySatisfy(header -> assertThat(header)
                .startsWith(SESSION + "=")
                .contains("HttpOnly", "Secure", "SameSite=Strict", "Path=/api", "Max-Age=3600"));

        mockMvc.perform(get("/api/users/me").cookie(login.getCookie(SESSION)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("neo@x.com"));
    }

    @Test
    void meRequiresSession() throws Exception {
        mockMvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void cookieWithoutCsrfTokenCannotWrite() throws Exception {
        Cookie session = login("10.1.0.2").getCookie(SESSION);

        mockMvc.perform(post("/api/notes/users/{id}/notes", user.getId()).cookie(session)
                .contentType(MediaType.APPLICATION_JSON).content(NOTE))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));

        assertThat(noteRepository.count()).isZero();
    }

    @Test
    void cookieWithCsrfTokenCanWrite() throws Exception {
        MockHttpServletResponse login = login("10.1.0.3");
        Cookie xsrf = login.getCookie(XSRF);

        mockMvc.perform(post("/api/notes/users/{id}/notes", user.getId()).cookie(login.getCookie(SESSION), xsrf)
                .header("X-XSRF-TOKEN", xsrf.getValue())
                .contentType(MediaType.APPLICATION_JSON).content(NOTE))
                .andExpect(status().isCreated());
    }

    @Test
    void invalidCookieIsRejectedButDoesNotBlockLogin() throws Exception {
        Cookie invalid = new Cookie(SESSION, "no-es-un-jwt");

        mockMvc.perform(get("/api/users/me").cookie(invalid)).andExpect(status().isUnauthorized());
        login("10.1.0.4", invalid);
    }

    @Test
    void logoutExpiresCookie() throws Exception {
        MockHttpServletResponse login = login("10.1.0.5");
        Cookie xsrf = login.getCookie(XSRF);

        mockMvc.perform(post("/api/users/logout").cookie(login.getCookie(SESSION), xsrf)
                .header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isNoContent())
                .andExpect(cookie().maxAge(SESSION, 0));
    }
}
