package com.contatodo.application.validators;

import com.contatodo.application.dto.request.ChangePasswordRequest;
import com.contatodo.shared.constants.UserConstants;
import com.contatodo.shared.exceptions.InvalidRequestException;
import com.contatodo.shared.validators.FieldValidator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link UserValidator} password change rules.
 */
class UserValidatorTest {

    private final UserValidator validator = new UserValidator(new FieldValidator());

    private ChangePasswordRequest request(String currentPassword, String newPassword) {
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword(currentPassword);
        request.setNewPassword(newPassword);
        return request;
    }

    @Test
    void changePasswordAcceptsAValidNewPassword() {
        assertDoesNotThrow(() -> validator.validateChangePasswordRequest(request("secret123", "NewSecret#1")));
    }

    @Test
    void changePasswordRejectsAMissingCurrentPassword() {
        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> validator.validateChangePasswordRequest(request(null, "NewSecret#1"))
        );

        assertTrue(exception.getDetails().stream()
                .anyMatch(detail -> detail.contains(UserConstants.USER_CURRENT_PASSWORD_REQUIRED)));
    }

    @Test
    void changePasswordRejectsAMissingNewPassword() {
        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> validator.validateChangePasswordRequest(request("secret123", null))
        );

        assertTrue(exception.getDetails().stream()
                .anyMatch(detail -> detail.contains(UserConstants.USER_NEW_PASSWORD_REQUIRED)));
    }

    @Test
    void changePasswordRejectsAWeakNewPassword() {
        assertThrows(
                InvalidRequestException.class,
                () -> validator.validateChangePasswordRequest(request("secret123", "weak"))
        );
    }
}
