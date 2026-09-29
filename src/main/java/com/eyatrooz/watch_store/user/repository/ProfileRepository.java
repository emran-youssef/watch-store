package com.eyatrooz.watch_store.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.eyatrooz.watch_store.user.entity.Profile;

public interface ProfileRepository extends JpaRepository<Profile, Long> {

}
