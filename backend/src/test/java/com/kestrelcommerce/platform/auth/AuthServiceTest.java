package com.kestrelcommerce.platform.auth;

import com.kestrelcommerce.platform.auth.dto.AuthResponse;
import com.kestrelcommerce.platform.auth.dto.LoginRequest;
import com.kestrelcommerce.platform.auth.dto.RegisterRequest;
import com.kestrelcommerce.platform.common.ConflictException;
import com.kestrelcommerce.platform.security.JwtTokenProvider;
import com.kestrelcommerce.platform.security.UserPrincipal;
import com.kestrelcommerce.platform.user.User;
import com.kestrelcommerce.platform.user.UserRepository;
import com.kestrelcommerce.platform.user.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_normalizesEmail_hashesPassword_assignsCustomerRole() {
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(passwordEncoder.encode("StrongPass1")).thenReturn("hashed-value");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            ReflectionTestUtils.setField(u, "id", UUID.randomUUID());
            return u;
        });
        when(jwtTokenProvider.generateToken(any(UserPrincipal.class))).thenReturn("jwt-token");
        when(jwtTokenProvider.getExpirationSeconds()).thenReturn(3600L);

        AuthResponse response = authService.register(
                new RegisterRequest("  Alice Park  ", "  ALICE@Example.COM ", "StrongPass1")
        );

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertThat(saved.getEmail()).isEqualTo("alice@example.com");
        assertThat(saved.getFullName()).isEqualTo("Alice Park");
        assertThat(saved.getPasswordHash()).isEqualTo("hashed-value");
        assertThat(saved.getRole()).isEqualTo(UserRole.CUSTOMER);
        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
    }

    @Test
    void register_duplicateEmail_throwsConflict() {
        when(userRepository.existsByEmail("dup@example.com")).thenReturn(true);

        assertThatThrownBy(() ->
                authService.register(new RegisterRequest("Dup User", "dup@example.com", "StrongPass1"))
        ).isInstanceOf(ConflictException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void login_validCredentials_returnsTokenAndProfile() {
        UUID userId = UUID.randomUUID();
        User user = new User("maya@example.com", "hash", "Maya Lin", UserRole.CUSTOMER);
        ReflectionTestUtils.setField(user, "id", userId);
        UserPrincipal principal = new UserPrincipal(user);

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
        when(jwtTokenProvider.generateToken(principal)).thenReturn("signed-jwt");
        when(jwtTokenProvider.getExpirationSeconds()).thenReturn(3600L);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        AuthResponse response = authService.login(new LoginRequest("MAYA@example.com", "StrongPass1"));

        assertThat(response.accessToken()).isEqualTo("signed-jwt");
        assertThat(response.user().email()).isEqualTo("maya@example.com");
    }
}
