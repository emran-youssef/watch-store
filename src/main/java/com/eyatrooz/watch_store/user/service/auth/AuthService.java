package com.eyatrooz.watch_store.user.service.auth;

import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.security.TokenService;
import com.eyatrooz.watch_store.user.dto.auth.*;
import com.eyatrooz.watch_store.user.entity.User;
import com.eyatrooz.watch_store.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final TokenService tokenService;

    @Transactional
    public LoginResult register(RegisterRequest request){
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email))
            throw new ApiException(ErrorType.DUPLICATE_ACCOUNT, "An account with this email already exists");

        var newUser = User.registerCustomer(email, hashPassword(request.password()));
        var savedUser = userRepository.save(newUser);

        var user = UserSummary.from(savedUser);
        var token = tokenService.createToken(user);

        log.info("------ User registered: id={}, token created (auto login) ------", savedUser.getId());

        return new LoginResult(
                new AuthSession(user, token.expiresAt()), tokenService.createCookie(token));
    }

    @Transactional(readOnly = true)
    public LoginResult login(LoginRequest request){
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        var user = userRepository.findByEmail(email)
                .filter(u-> passwordEncoder.matches(request.password(), u.getPassword()))
                .orElseThrow(()-> {
                    log.warn("------ Failed login attempt: email={} ------", email);
                    return new ApiException(ErrorType.INVALID_CREDENTIALS, "Invalid email or password");
                });

        var token = tokenService.createToken(UserSummary.from(user));

        log.info("------ User logged in, and token created: id={} ------", user.getId());

        return new LoginResult(
                new AuthSession(UserSummary.from(user), token.expiresAt()), tokenService.createCookie(token));
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request){
        var user = userRepository.findById(userId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find your account!"));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            log.warn("------ Failed password change, wrong current password: userId={} ------", userId);
            throw new ApiException(ErrorType.INCORRECT_PASSWORD, "Your current password is incorrect");
        }

        if (request.newPassword().equals(request.currentPassword()))
            throw new ApiException(ErrorType.VALIDATION_FAILED, "Your new password must be different from your current one");

        user.setPassword(hashPassword(request.newPassword()));

        log.info("------ Password changed: userId={} ------", userId);
    }

    // Turns a plain password into a BCrypt hash
    private String hashPassword(String password){
        return passwordEncoder.encode(password);
    }

}
