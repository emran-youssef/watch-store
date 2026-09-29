package com.eyatrooz.watch_store.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "profiles")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Profile {

	@Id
	@Column(name = "user_id")
	private Long userId;

	@MapsId
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id")
	private User user;

	@Setter
	@Column(name = "first_name", nullable = false, length = 100)
	private String firstName;

	@Setter
	@Column(name = "last_name", nullable = false, length = 100)
	private String lastName;

	@Setter
	@Column(nullable = false, length = 20)
	private String phone;

	@Setter
	@Column(name = "profile_image_url", length = 512)
	private String profileImageUrl;

	private Profile(User user, String firstName, String lastName, String phone) {
		this.user = user;
		this.firstName = firstName;
		this.lastName = lastName;
		this.phone = phone;
	}

    public static Profile create(User user, String firstName, String lastName, String phone){
        return new Profile(user, firstName, lastName, phone);
    }
}
