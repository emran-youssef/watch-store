package com.eyatrooz.watch_store.user.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.eyatrooz.watch_store.user.entity.Profile;

public interface ProfileRepository extends JpaRepository<Profile, Long> {

    @Query("""
            SELECT p FROM Profile p
            JOIN FETCH p.user
            WHERE p.userId IN :userIds
            """)
    // The profiles of these users, with each user loaded in the same query
    List<Profile> findAllByUserIds(@Param("userIds") Collection<Long> userIds);
}
