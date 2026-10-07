package com.eyatrooz.watch_store.cart.entity;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import com.eyatrooz.watch_store.user.entity.User;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "carts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Cart {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

	@Column(name = "date_created", nullable = false, updatable = false)
	private Instant dateCreated;

    @OneToMany(mappedBy = "cart")
    private Set<CartItem> items = new HashSet<>();

	private Cart(User user) {
		this.user = user;
	}

	public static Cart create(User user) {
		return new Cart(user);
	}

	@PrePersist
	void onCreate() {
		dateCreated = Instant.now();
	}

    public void addCartItem(CartItem item) {
        items.add(item);
    }

    public void removeCartItem(CartItem item) {
        items.remove(item);
    }
}
