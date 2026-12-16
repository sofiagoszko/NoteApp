package com.hirelens.noteapp.dto;

import com.hirelens.noteapp.enums.Role;
import com.hirelens.noteapp.models.User;


/** Respuesta de login y registro. El token no va en el cuerpo: viaja en una cookie HttpOnly. */
public record AuthResponse(UserSummary user) {

    public record UserSummary(Long id, String nickname, String email, Role role) {

        public static UserSummary from(User user) {
            return new UserSummary(user.getId(), user.getNickname(), user.getEmail(), user.getRole());
        }
    }

    public static AuthResponse of(User user) {
        return new AuthResponse(UserSummary.from(user));
    }
}
