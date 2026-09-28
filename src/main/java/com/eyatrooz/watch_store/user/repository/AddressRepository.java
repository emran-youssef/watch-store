package com.eyatrooz.watch_store.user.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.eyatrooz.watch_store.user.entity.Address;

public interface AddressRepository extends JpaRepository<Address, Long> {

	List<Address> findByUser_IdOrderByIdAsc(Long userId);

    // Scoped by owner so one user can never read or change another user's address
	Optional<Address> findByIdAndUser_Id(Long id, Long userId);
}
