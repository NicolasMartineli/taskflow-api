package com.nicolasmartineli.taskflow_api.services;

import com.nicolasmartineli.taskflow_api.dtos.user.UserCreateRequest;
import com.nicolasmartineli.taskflow_api.dtos.user.UserUpdateRequest;
import com.nicolasmartineli.taskflow_api.exceptions.DuplicateResourceException;
import com.nicolasmartineli.taskflow_api.mappers.UserMapper;
import com.nicolasmartineli.taskflow_api.models.User;
import com.nicolasmartineli.taskflow_api.repositories.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    @InjectMocks
    UserService userService;

    @Mock
    UserRepository userRepository;

    @Mock
    UserMapper userMapper;

    @Mock
    PasswordEncoder passwordEncoder;

    @Mock
    TeamAccessService teamAccessService;

    @Test
    void shouldFailWhenEmailAlreadyExists() {
        UserCreateRequest userCreateRequest = new UserCreateRequest(
                "Nícolas",
                "nicolas@gmail.com",
                "123"
        );

        Mockito.when(userRepository.existsByEmail(userCreateRequest.email())).thenReturn(true);

        assertThatThrownBy(() -> userService.create(userCreateRequest))
                .isInstanceOf(DuplicateResourceException.class);

        Mockito.verify(userRepository, Mockito.never()).save(Mockito.any());
    }

    @Test
    void shouldHashPasswordWhenCreatingUser() {
        UserCreateRequest request = new UserCreateRequest(
                "Nícolas",
                "nicolas@gmail.com",
                "123"
        );

        User entity = new User();
        entity.setId(UUID.randomUUID());
        entity.setName(request.name());
        entity.setEmail(request.email());
        entity.setPassword(request.password());

        String hashedPassword = "$2a$10$hashedPasswordExample";

        Mockito.when(userRepository.existsByEmail(request.email())).thenReturn(false);
        Mockito.when(userMapper.toEntity(request)).thenReturn(entity);
        Mockito.when(passwordEncoder.encode("123")).thenReturn(hashedPassword);
        Mockito.when(userRepository.save(entity)).thenReturn(entity);

        userService.create(request);

        Mockito.verify(userRepository).save(Mockito.argThat(savedUser ->
                savedUser.getPassword().equals(hashedPassword) &&
                        !savedUser.getPassword().equals("123")
        ));
    }

    @Test
    void shouldAllowUpdateWhenKeepingSameEmail() {
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);
        user.setName("Nícolas");
        user.setEmail("nicolas@gmail.com");

        UserUpdateRequest request = new UserUpdateRequest(
                "Nícolas Atualizado",
                "nicolas@gmail.com"
        );

        Mockito.when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        userService.update(userId, request);

        Mockito.verify(teamAccessService).checkSelfAccess(userId);
        Mockito.verify(userRepository, Mockito.never()).existsByEmail(Mockito.any());
        Mockito.verify(userMapper).updateEntityFromRequest(request, user);
        Mockito.verify(userRepository).save(user);
    }

    @Test
    void shouldFailWhenUpdatingToAnotherUsersEmail() {
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);
        user.setName("Nícolas");
        user.setEmail("nicolas@gmail.com");

        UserUpdateRequest request = new UserUpdateRequest(
                "Nícolas",
                "outro@gmail.com"
        );

        Mockito.when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        Mockito.when(userRepository.existsByEmail("outro@gmail.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.update(userId, request))
                .isInstanceOf(DuplicateResourceException.class);

        Mockito.verify(teamAccessService).checkSelfAccess(userId);
        Mockito.verify(userRepository, Mockito.never()).save(Mockito.any());
    }
}