package com.eyatrooz.watch_store.user.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.eyatrooz.watch_store.user.entity.User;
import org.springframework.data.jpa.repository.Query;

public interface UserRepository extends JpaRepository<User, Long> {

	boolean existsByEmail(String email);
	Optional<User> findByEmail(String email);

    @Query("""
            SELECT u.email FROM User u WHERE u.role = OWNER
            """)
    List<String> listOwnersEmails();
}
