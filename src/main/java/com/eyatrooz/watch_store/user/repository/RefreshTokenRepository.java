package com.eyatrooz.watch_store.user.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.eyatrooz.watch_store.user.entity.RefreshToken;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

	// Finds the saved token from the hash of the cookie value
	Optional<RefreshToken> findByTokenHash(String tokenHash);

	// Logout: turns off this device's token
	void deleteByTokenHash(String tokenHash);

	// Password change: turns off all of the user's tokens
	void deleteByUser_Id(Long userId);
}
