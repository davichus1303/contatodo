package com.contatodo.adapters.inbound.web;

import com.contatodo.application.dto.request.ChangePasswordRequest;
import com.contatodo.application.dto.request.CreateUserRequest;
import com.contatodo.application.dto.request.LoginRequest;
import com.contatodo.application.dto.request.UpdateUserRequest;
import com.contatodo.application.dto.response.LoginResponse;
import com.contatodo.application.dto.response.UserResponse;
import com.contatodo.application.services.UserService;
import com.contatodo.shared.constants.AuthConstants;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.constants.UserConstants;
import com.contatodo.shared.response.ApiResponse;
import com.contatodo.shared.response.WebResponses;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

/**
 * REST controller for user endpoints.
 */
@RestController
@RequestMapping
public class UserController {

    private final UserService userService;

    /**
     * Creates a user controller.
     *
     * @param userService User service.
     */
    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * Creates a new user.
     *
     * <p>The endpoint is public so an anonymous visitor can register, and the
     * account is created inactive and without a role. When a valid token is
     * present the caller needs the create permission over the users module and
     * the user in session is recorded as the creator of the new user.</p>
     *
     * @param request Create user request.
     * @return Created user response.
     */
    @PostMapping("/users")
    public ResponseEntity<ApiResponse<UserResponse>> createUser(@RequestBody CreateUserRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean authenticated = authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
        String sessionEmail = authenticated ? authentication.getName() : null;
        UserResponse user = userService.createUser(request, Optional.ofNullable(sessionEmail));
        return WebResponses.ok(UserConstants.USER_CREATED, user);
    }

    /**
     * Updates an existing user.
     *
     * @param id User identifier.
     * @param request Update user request.
     * @return Updated user response.
     */
    @PutMapping("/users/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> updateUser(
            @PathVariable String id,
            @RequestBody UpdateUserRequest request
    ) {
        UserResponse user = userService.updateUser(id, request);
        return WebResponses.ok(UserConstants.USER_UPDATED, user);
    }

    /**
     * Performs logical delete on a user.
     *
     * @param id User identifier.
     * @return Success response without data.
     */
    @DeleteMapping("/users/{id}")
    public ResponseEntity<ApiResponse<List<Object>>> deleteUser(@PathVariable String id) {
        userService.deleteUser(id);
        return WebResponses.okNoData(UserConstants.USER_DELETED);
    }

    /**
     * Retrieves all active users of a company.
     *
     * @param companyOid Company selected by a root session.
     * @return List of users.
     */
    @GetMapping("/users")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAllUsers(@RequestParam(required = false) String companyOid) {
        List<UserResponse> users = userService.getAllUsers(companyOid);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, users);
    }

    /**
     * Retrieves the users that can be picked as the contact of a company.
     *
     * <p>This read is not company scoped: the contact may belong to any
     * company, so a root session receives every active user.</p>
     *
     * @return List of users.
     */
    @GetMapping("/users/contacts")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getContactCandidates() {
        List<UserResponse> users = userService.getContactCandidates();
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, users);
    }

    /**
     * Retrieves a user by email.
     *
     * @param email User email.
     * @return User response.
     */
    @GetMapping("/users/email/{email}")
    public ResponseEntity<ApiResponse<UserResponse>> getUserByEmail(@PathVariable String email) {
        UserResponse user = userService.getUserByEmail(email);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, user);
    }

    /**
     * Retrieves the profile of the authenticated user.
     *
     * @return Authenticated user profile.
     */
    @GetMapping("/users/me")
    public ResponseEntity<ApiResponse<UserResponse>> getCurrentUserProfile() {
        UserResponse user = userService.getCurrentUserProfile();
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, user);
    }

    /**
     * Changes the password of the authenticated user.
     *
     * @param request Change password request.
     * @return Success response without data.
     */
    @PutMapping("/users/me/password")
    public ResponseEntity<ApiResponse<List<Object>>> changePassword(@RequestBody ChangePasswordRequest request) {
        userService.changePassword(request);
        return WebResponses.okNoData(UserConstants.USER_PASSWORD_CHANGED);
    }

    /**
     * Authenticates a user and returns a JWT token.
     *
     * @param request Login request.
     * @return Login response with token.
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@RequestBody LoginRequest request) {
        LoginResponse loginResponse = userService.login(request);
        return WebResponses.ok(AuthConstants.LOGIN_SUCCESS, loginResponse);
    }
}
