package com.oceancode.coursereview.controllers;

import com.oceancode.coursereview.domain.dtos.CurrentUserResponse;
import com.oceancode.coursereview.domain.dtos.ForgotPasswordRequest;
import com.oceancode.coursereview.domain.dtos.JwtResponse;
import com.oceancode.coursereview.domain.dtos.LoginRequest;
import com.oceancode.coursereview.domain.dtos.RegisterRequest;
import com.oceancode.coursereview.domain.dtos.ResetPasswordRequest;
import com.oceancode.coursereview.domain.dtos.VerifyEmailRequest;
import com.oceancode.coursereview.domain.entities.Role;
import com.oceancode.coursereview.domain.entities.User;
import com.oceancode.coursereview.security.JwtUtil;
import com.oceancode.coursereview.security.LoginAttemptLimiter;
import com.oceancode.coursereview.services.AccountService;
import com.oceancode.coursereview.services.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final AccountService accountService;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptLimiter loginAttemptLimiter;

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {

        // Check if user already exists
        if (userService.existsByEmail(request.getEmail())) {
            return ResponseEntity.badRequest()
                    .body("Error: Email is already in use!");
        }

        // Create new user
        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .program(request.getProgram())
                .year(request.getYear())
                .role(Role.USER)
                .build();

        userService.save(user);
        accountService.sendVerificationEmail(user);

        // Generate JWT token
        String jwt = jwtUtil.generateToken(user.getEmail());

        return ResponseEntity.ok(new JwtResponse(user.getId(), jwt, user.getEmail(), user.getName(),
                user.getProgram(), user.getYear(), user.getRole(), user.getEmailVerifiedAt() != null));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        if (!loginAttemptLimiter.tryAttempt(request.getEmail())) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body("Too many failed login attempts. Please try again in "
                            + LoginAttemptLimiter.LOCK_DURATION.toMinutes() + " minutes.");
        }

        try {
            // Authenticate user
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getEmail(),
                            request.getPassword())
            );
        } catch (BadCredentialsException e) {
            return ResponseEntity.badRequest()
                    .body("Error: Invalid email or password!");
        }
        loginAttemptLimiter.reset(request.getEmail());

        // Get user details
        User user = userService.findByEmail(request.getEmail());

        // Generate JWT token
        String jwt = jwtUtil.generateToken(user.getEmail());

        return ResponseEntity.ok(new JwtResponse(user.getId(), jwt, user.getEmail(), user.getName(),
                user.getProgram(), user.getYear(), user.getRole(), user.getEmailVerifiedAt() != null));
    }

    @GetMapping("/me")
    public CurrentUserResponse getCurrentUser(Authentication authentication) {
        return CurrentUserResponse.from(userService.findByEmail(authentication.getName()));
    }

    @PostMapping("/verify-email")
    public ResponseEntity<Void> verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        accountService.verifyEmail(request.getToken());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/resend-verification")
    public ResponseEntity<?> resendVerification(Authentication authentication) {
        User user = userService.findByEmail(authentication.getName());
        if (user.getEmailVerifiedAt() == null && !accountService.sendVerificationEmail(user)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body("Too many emails sent. Please check your inbox and spam folder, or try again in an hour.");
        }
        return ResponseEntity.noContent().build();
    }

    // Always succeeds, so it doesn't reveal which emails have accounts
    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        accountService.requestPasswordReset(request.getEmail());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        accountService.resetPassword(request.getToken(), request.getPassword());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/delete")
    public ResponseEntity<Void> deleteUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userEmail = authentication.getName();

        userService.deleteByEmail(userEmail);
        return ResponseEntity.noContent().build();
    }

}
