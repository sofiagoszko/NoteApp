package com.hirelens.noteapp.controllers;

import com.hirelens.noteapp.dto.AuthResponse;
import com.hirelens.noteapp.dto.AuthResponse.UserSummary;
import com.hirelens.noteapp.dto.LoginRequest;
import com.hirelens.noteapp.dto.UserDTO;
import com.hirelens.noteapp.dto.UserDTOEdit;
import com.hirelens.noteapp.dto.UserDTOPass;
import com.hirelens.noteapp.exceptions.InvalidCredentialsException;
import com.hirelens.noteapp.models.User;
import com.hirelens.noteapp.security.AuthCookieService;
import com.hirelens.noteapp.security.JwtService;
import com.hirelens.noteapp.services.UserService;
import com.hirelens.noteapp.responses.Response;

import jakarta.validation.Valid;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final JwtService jwtService;
    private final AuthCookieService authCookies;

    public UserController(UserService userService, JwtService jwtService, AuthCookieService authCookies) {
        this.userService = userService;
        this.jwtService = jwtService;
        this.authCookies = authCookies;
    }

    // POST /api/users/register  
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody UserDTO userDTO) {
        User user = userService.createUser(userDTO);
        return withSession(HttpStatus.CREATED, user);
    }

    // POST /api/users/login 
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest credentials) {
        User user = userService.authenticate(credentials.email(), credentials.password())
                .orElseThrow(InvalidCredentialsException::new);
        return withSession(HttpStatus.OK, user);
    }

    // POST /api/users/logout
    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, authCookies.expire().toString())
                .build();
    }

    // GET /api/users/me
    @GetMapping("/me")
    public UserSummary getCurrentUser(Authentication authentication) {
        return UserSummary.from(userService.getUserById(Long.valueOf(authentication.getName())));
    }

    // GET /api/users/{id}
    @GetMapping("/{id}")
    @PreAuthorize("@authz.isSelfOrAdmin(#id, authentication)")
    public UserSummary getUserById(@PathVariable Long id) {
        return UserSummary.from(userService.getUserById(id));
    }

    // PUT /api/users/{id}
    @PutMapping("/{id}")
    @PreAuthorize("@authz.isSelfOrAdmin(#id, authentication)")
    public ResponseEntity<Response<UserDTOEdit>> editUser(@PathVariable Long id, @Valid @RequestBody UserDTOEdit userDTO) {
        userService.editUser(id, userDTO);
        return ResponseEntity.ok(new Response<>(true, "Usuario actualizado", userDTO));
    }

    // PATCH /api/users/{id}/password
    @PatchMapping("/{id}/password")
    @PreAuthorize("@authz.isSelfOrAdmin(#id, authentication)")
    public ResponseEntity<Response<Void>> changePassword(@PathVariable Long id, @Valid @RequestBody UserDTOPass userDTO,
                                            Authentication authentication) {
        boolean ownAccount = String.valueOf(id).equals(authentication.getName());
        userService.changePassword(id, userDTO, ownAccount);
        return ResponseEntity.ok(new Response<>(true, "Contraseña actualizada", null));
    }

    // DELETE /api/users/{id}
    @DeleteMapping("/{id}")
    @PreAuthorize("@authz.isSelfOrAdmin(#id, authentication)")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<AuthResponse> withSession(HttpStatus status, User user) {
        return ResponseEntity.status(status)
                .header(HttpHeaders.SET_COOKIE, authCookies.create(jwtService.generateToken(user)).toString())
                .body(AuthResponse.of(user));
    }
}
