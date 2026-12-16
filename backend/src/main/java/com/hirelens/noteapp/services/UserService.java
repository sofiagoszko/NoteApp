package com.hirelens.noteapp.services;

import org.springframework.stereotype.Service;

import com.hirelens.noteapp.models.User;
import com.hirelens.noteapp.dto.UserDTO;
import com.hirelens.noteapp.dto.UserDTOEdit;
import com.hirelens.noteapp.dto.UserDTOPass;
import com.hirelens.noteapp.enums.Role;
import com.hirelens.noteapp.exceptions.BusinessException;
import com.hirelens.noteapp.exceptions.ResourceNotFoundException;
import com.hirelens.noteapp.models.FieldLimits;
import com.hirelens.noteapp.repositories.UserRepository;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    /** Se compara contra este hash si el email no existe, para que el tiempo de respuesta no lo revele. */
    private final String decoyHash;

    public UserService(UserRepository userRepository, BCryptPasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.decoyHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    public List<String> validateUser(UserDTO userDTO) {
        List<String> errors = new ArrayList<>();    

        if(getUserByNickname(userDTO.getNickname()).isPresent()) {
            errors.add("Nickname ya en uso");
        }

        if(getUserByEmail(userDTO.getEmail()).isPresent()) {
            errors.add("Email ya en uso");
        }

        return errors;
    }

    public void validatePassword(String password, String passwordConfirm) {
        if(!password.equals(passwordConfirm)) {
            throw new BusinessException("Las contraseñas no coinciden");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > FieldLimits.PASSWORD_MAX) {
            throw new BusinessException("La contraseña es demasiado larga");
        }
    } 

    public User createUser(UserDTO userDTO) {
        List<String> validationErrors = validateUser(userDTO);
        validatePassword(userDTO.getPassword(), userDTO.getPasswordConfirm());

        if(!validationErrors.isEmpty()) {
            throw new BusinessException("Errores de validación: " + String.join(", ", validationErrors));
        }

        User user = new User();
        user.setNickname(userDTO.getNickname());
        user.setEmail(userDTO.getEmail());
        user.setPassword(passwordEncoder.encode(userDTO.getPassword()));
        user.setRole(Role.USER);
        user.setNotes(new ArrayList<>());

        return userRepository.save(user);
    }

    public void editUser(Long id, UserDTOEdit userDTO) {
        User existingUser = getUserById(id);

        if (!existingUser.getNickname().equals(userDTO.getNickname()) &&
            getUserByNickname(userDTO.getNickname()).isPresent()) {
            throw new BusinessException("Nickname ya en uso");
        }
        
        if (!existingUser.getEmail().equals(userDTO.getEmail()) &&
            getUserByEmail(userDTO.getEmail()).isPresent()) {
            throw new BusinessException("Email ya en uso");
        }      

        existingUser.setNickname(userDTO.getNickname());
        existingUser.setEmail(userDTO.getEmail());      
        userRepository.save(existingUser);
    }

    public void changePassword(Long id, UserDTOPass userDTO, boolean requireCurrentPassword) {
        User existingUser = getUserById(id);

        if (requireCurrentPassword && (userDTO.getCurrentPassword() == null
                || !passwordEncoder.matches(userDTO.getCurrentPassword(), existingUser.getPassword()))) {
            throw new BusinessException("La contraseña actual es incorrecta");
        }

        validatePassword(userDTO.getPassword(), userDTO.getPasswordConfirm());
        existingUser.setPassword(passwordEncoder.encode(userDTO.getPassword()));        
        userRepository.save(existingUser);
    }

    public void deleteUser(Long id) {
        userRepository.delete(getUserById(id));
    }

    public Optional<User> authenticate(String email, String rawPassword) {
        Optional<User> user = getUserByEmail(email);
        boolean matches = passwordEncoder.matches(rawPassword, user.map(User::getPassword).orElse(decoyHash));
        return matches ? user : Optional.empty();
    }

    public Optional<User> getUserByNickname(String nickname) {
        return userRepository.findByNickname(nickname);
    }

    public Optional<User> getUserByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }
}
