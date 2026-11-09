package com.eyatrooz.watch_store.user.service.auth;

import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.user.dto.auth.ChangePasswordRequest;
import com.eyatrooz.watch_store.user.dto.auth.LoginRequest;
import com.eyatrooz.watch_store.user.dto.auth.RegisterRequest;
import com.eyatrooz.watch_store.user.dto.auth.UserSummary;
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

    @Transactional
    public UserSummary register(RegisterRequest request){
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email))
            throw new ApiException(ErrorType.DUPLICATE_ACCOUNT, "An account with this email already exists");

        var newUser = User.registerCustomer(email, hashPassword(request.password()));
        var savedUser = userRepository.save(newUser);

        log.info("------ User registered: id={} ------", savedUser.getId());

        return UserSummary.from(savedUser);
    }

    @Transactional(readOnly = true)
    public UserSummary login(LoginRequest request){
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        var user = userRepository.findByEmail(email)
                .filter(u-> passwordEncoder.matches(request.password(), u.getPassword()))
                .orElseThrow(()-> {
                    log.warn("------ Failed login attempt: email={} ------", email);
                    return new ApiException(ErrorType.INVALID_CREDENTIALS, "Invalid email or password");
                });

        log.info("------ User logged in: id={} ------", user.getId());

        return UserSummary.from(user);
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
