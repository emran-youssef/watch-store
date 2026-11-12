package com.eyatrooz.watch_store.user.service.auth;

import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.security.TokenService;
import com.eyatrooz.watch_store.user.dto.auth.*;
import com.eyatrooz.watch_store.user.entity.RefreshToken;
import com.eyatrooz.watch_store.user.entity.User;
import com.eyatrooz.watch_store.user.repository.RefreshTokenRepository;
import com.eyatrooz.watch_store.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseCookie;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {
    private final RefreshTokenRepository refreshTokenRepository;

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
        var accessToken = tokenService.createAccessToken(user);

        var refreshToken = tokenService.createRefreshToken(user);
        saveRefreshToken(savedUser, refreshToken);

        log.info("------ User registered: id={}, accessToken & refresh created (auto login) ------", savedUser.getId());

        return new LoginResult(
                new AuthSession(user, accessToken.expiresAt()),
                tokenService.createCookie(accessToken),
                tokenService.createRefreshCookie(refreshToken)
        );
    }

    @Transactional
    public LoginResult login(LoginRequest request){
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        var user = userRepository.findByEmail(email)
                .filter(u-> passwordEncoder.matches(request.password(), u.getPassword()))
                .orElseThrow(()-> {
                    log.warn("------ Failed login attempt: email={} ------", email);
                    return new ApiException(ErrorType.INVALID_CREDENTIALS, "Invalid email or password");
                });

        var accessToken = tokenService.createAccessToken(UserSummary.from(user));

        var refreshToken = tokenService.createRefreshToken(UserSummary.from(user));
        saveRefreshToken(user, refreshToken);

        log.info("------ User logged in, access & refresh token created: id={} ------", user.getId());

        return new LoginResult(
                new AuthSession(UserSummary.from(user), accessToken.expiresAt()),
                tokenService.createCookie(accessToken),
                tokenService.createRefreshCookie(refreshToken));
    }

    @Transactional(readOnly = true)
    // Gives a new access token if the refresh token is saved and not expired
    public RefreshResult refresh(String refreshToken){
        if (refreshToken == null || refreshToken.isBlank())
            throw new ApiException(ErrorType.UNAUTHENTICATED, "Please log in to continue");

        var savedToken = refreshTokenRepository.findByTokenHash(tokenService.hash(refreshToken))
                .filter(t -> t.getExpiresAt().isAfter(Instant.now()))
                .orElseThrow(() -> new ApiException(ErrorType.UNAUTHENTICATED, "Please log in to continue"));

        var user = UserSummary.from(savedToken.getUser());
        var accessToken = tokenService.createAccessToken(user);

        log.info("------ Access token refreshed: id={} ------", user.id());

        return new RefreshResult(
                new AuthSession(user, accessToken.expiresAt()),
                tokenService.createCookie(accessToken));
    }

    @Transactional
    public void logout(String refreshToken){
        if (refreshToken == null || refreshToken.isBlank())
            return;

        refreshTokenRepository.deleteByTokenHash(tokenService.hash(refreshToken));

        log.info("------ User logged out, refresh token deleted ------");
    }

    @Transactional
    // Logs out every device, then gives this device a new refresh cookie
    public ResponseCookie changePassword(Long userId, ChangePasswordRequest request){
        var user = userRepository.findById(userId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Couldn't find your account!"));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            log.warn("------ Failed password change, wrong current password: userId={} ------", userId);
            throw new ApiException(ErrorType.INCORRECT_PASSWORD, "Your current password is incorrect");
        }

        if (request.newPassword().equals(request.currentPassword()))
            throw new ApiException(ErrorType.VALIDATION_FAILED, "Your new password must be different from your current one");

        user.setPassword(hashPassword(request.newPassword()));

        // Kicks out anyone else logged in with the old password, through their refresh token
        refreshTokenRepository.deleteByUser_Id(userId);

        var refreshToken = tokenService.createRefreshToken(UserSummary.from(user));
        saveRefreshToken(user, refreshToken);

        log.info("------ Password changed, all refresh tokens deleted: userId={} ------", userId);

        return tokenService.createRefreshCookie(refreshToken);
    }

    // Saves the hash of the refresh token, never the token itself
    private void saveRefreshToken(User user, TokenService.Token refreshToken){
        refreshTokenRepository.save(
                RefreshToken.create(user, tokenService.hash(refreshToken.value()), refreshToken.expiresAt()));
    }

    // Turns a plain password into a BCrypt hash
    private String hashPassword(String password){
        return passwordEncoder.encode(password);
    }

}
