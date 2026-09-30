package com.eyatrooz.watch_store.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "addresses")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Address {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@Setter
	@Column(nullable = false, length = 100)
	private String city;

	@Setter
	@Column(nullable = false)
	private String street;

	@Setter
	@Column(name = "building_number", length = 20)
	private String buildingNumber;

	@Setter
	@Column(length = 500)
	private String notes;

	private Address(User user, String city, String street, String buildingNumber, String notes) {
		this.user = user;
		this.city = city;
		this.street = street;
		this.buildingNumber = buildingNumber;
		this.notes = notes;
	}

	public static Address create(User user, String city, String street, String buildingNumber, String notes) {
		return new Address(user, city, street, buildingNumber, notes);
	}
}
