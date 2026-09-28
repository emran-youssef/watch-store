package com.eyatrooz.watch_store.user.service;

import com.eyatrooz.watch_store.common.error.ApiException;
import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.user.dto.RegisterRequest;
import com.eyatrooz.watch_store.user.dto.UserSummary;
import com.eyatrooz.watch_store.user.entity.User;
import com.eyatrooz.watch_store.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;

    @Transactional
    public UserSummary register(RegisterRequest request){
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email))
            throw new ApiException(ErrorType.DUPLICATE_ACCOUNT, "An account with this email already exists");

        var newUser = User.registerCustomer(email, request.password());
        var savedUser = userRepository.save(newUser);

        return UserSummary.from(savedUser);
    }

}
