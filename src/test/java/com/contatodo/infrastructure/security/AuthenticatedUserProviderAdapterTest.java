package com.contatodo.infrastructure.security;

import com.contatodo.domain.entities.User;
import com.contatodo.domain.repositories.UserRepository;
import com.contatodo.shared.constants.AuthConstants;
import com.contatodo.shared.constants.UserConstants;
import com.contatodo.shared.exceptions.ResourceNotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link AuthenticatedUserProviderAdapter}.
 */
@ExtendWith(MockitoExtension.class)
class AuthenticatedUserProviderAdapterTest {

    @Mock
    private UserRepository userRepository;

    private AuthenticatedUserProviderAdapter provider;

    @BeforeEach
    void setUp() {
        provider = new AuthenticatedUserProviderAdapter(userRepository);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getCurrentUserResolvesTheUserFromTheSessionEmail() {
        authenticate("david@example.com");
        when(userRepository.findActiveUserByEmail("david@example.com", false))
                .thenReturn(Optional.of(activeUser()));

        User user = provider.getCurrentUser();

        assertEquals("user-1", user.getId());
        verify(userRepository).findActiveUserByEmail("david@example.com", false);
    }

    @Test
    void getCurrentUserFailsWithoutAuthentication() {
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> provider.getCurrentUser()
        );

        assertEquals(AuthConstants.USER_NOT_AUTHENTICATED, exception.getMessage());
    }

    @Test
    void getCurrentUserFailsWhenTheSessionUserDoesNotExist() {
        authenticate("ghost@example.com");
        when(userRepository.findActiveUserByEmail("ghost@example.com", false)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> provider.getCurrentUser()
        );

        assertEquals(UserConstants.USER_NOT_FOUND, exception.getMessage());
    }

    @Test
    void getCurrentUserOidReturnsTheResolvedUserId() {
        authenticate("david@example.com");
        when(userRepository.findActiveUserByEmail("david@example.com", false))
                .thenReturn(Optional.of(activeUser()));

        assertEquals("user-1", provider.getCurrentUserOid());
    }

    @Test
    void getCurrentUserEmailReturnsTheSessionEmail() {
        authenticate("david@example.com");

        assertEquals("david@example.com", provider.getCurrentUserEmail());
    }

    private void authenticate(String email) {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(email, null, List.of()));
    }

    private User activeUser() {
        return User.builder()
                .id("user-1")
                .userName("david")
                .email("david@example.com")
                .password("hashed")
                .name("David")
                .build();
    }
}
