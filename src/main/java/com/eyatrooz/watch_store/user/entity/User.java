package com.eyatrooz.watch_store.user.entity;

import java.time.Instant;

import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.eyatrooz.watch_store.user.enums.Role;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class User {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Setter
	@Column(nullable = false, unique = true)
	private String email;

	@Setter
	@Column(nullable = false)
	private String password;

    //@JdbcTypeCode: because Hibernate expects a MySQL ENUM column
	@JdbcTypeCode(SqlTypes.VARCHAR)
    @Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private Role role = Role.CUSTOMER;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	public User(String email, String password) {
		this.email = email;
		this.password = password;
	}

	public static User registerCustomer(String email, String password) {
		User user = new User(email, password);
		user.role = Role.CUSTOMER;
		return user;
	}

	@PrePersist
	void onCreate() {
		createdAt = Instant.now();
	}
}
