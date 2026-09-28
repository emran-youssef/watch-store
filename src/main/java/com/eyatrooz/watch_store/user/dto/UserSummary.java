package com.eyatrooz.watch_store.user.dto;

import com.eyatrooz.watch_store.user.entity.User;
import com.eyatrooz.watch_store.user.enums.Role;

public record UserSummary(Long id, String email, Role role) {

	public static UserSummary from(User user) {
		return new UserSummary(user.getId(), user.getEmail(), user.getRole());
	}
}
