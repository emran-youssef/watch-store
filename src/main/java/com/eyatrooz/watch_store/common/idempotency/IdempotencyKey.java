package com.eyatrooz.watch_store.common.idempotency;

import java.time.Instant;
import java.util.UUID;

import com.eyatrooz.watch_store.order.entity.Order;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// One key sent by the frontend, linked to the order it created
@Entity
@Getter
@Table(name = "idempotency_keys")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class IdempotencyKey {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "idempotency_key", nullable = false, unique = true)
	private UUID idempotencyKey;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "order_id", nullable = false)
	private Order order;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	private IdempotencyKey(UUID idempotencyKey, Order order) {
		this.idempotencyKey = idempotencyKey;
		this.order = order;
	}

	public static IdempotencyKey create(UUID idempotencyKey, Order order) {
		return new IdempotencyKey(idempotencyKey, order);
	}

	@PrePersist
	void onCreate() {
		createdAt = Instant.now();
	}
}
