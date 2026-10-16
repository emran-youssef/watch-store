package com.eyatrooz.watch_store.order.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import com.eyatrooz.watch_store.order.enums.CancelledBy;
import com.eyatrooz.watch_store.order.enums.OrderStatus;
import com.eyatrooz.watch_store.order.enums.PaymentMethod;
import com.eyatrooz.watch_store.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Getter
@Table(name = "orders")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	// Empty for a guest order
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id")
	private User user;

	// Both set for a guest order, both empty for a customer's
	@Column(name = "guest_full_name", length = 200)
	private String guestFullName;

	@Column(name = "guest_email")
	private String guestEmail;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 20)
	private OrderStatus status;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(name = "payment_method", nullable = false, length = 20)
	private PaymentMethod paymentMethod;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal total;

	@Column(name = "delivery_city", nullable = false, length = 100)
	private String deliveryCity;

	@Column(name = "delivery_street", nullable = false)
	private String deliveryStreet;

	@Column(name = "delivery_building_number", length = 20)
	private String deliveryBuildingNumber;

	@Column(name = "delivery_notes", length = 500)
	private String deliveryNotes;

	@Column(nullable = false, length = 20)
	private String phone;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(name = "cancelled_by", length = 20)
	private CancelledBy cancelledBy;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	// Saving the order saves its items
	@OneToMany(mappedBy = "order", cascade = CascadeType.PERSIST)
	private Set<OrderItem> items = new HashSet<>();

	// The builder offers only these values: the status and payment method are set here
	@Builder
	private Order(
			User user, String guestFullName, String guestEmail,
			String deliveryCity, String deliveryStreet, String deliveryBuildingNumber,
			String deliveryNotes, String phone, BigDecimal total)
    {
		this.user = user;
		this.guestFullName = guestFullName;
		this.guestEmail = guestEmail;
		this.deliveryCity = deliveryCity;
		this.deliveryStreet = deliveryStreet;
		this.deliveryBuildingNumber = deliveryBuildingNumber;
		this.deliveryNotes = deliveryNotes;
		this.phone = phone;
		this.total = total;
		this.status = OrderStatus.PENDING;
		this.paymentMethod = PaymentMethod.CASH;
	}

	@PrePersist
	void onCreate() {
		createdAt = Instant.now();
	}

	public void addOrderItem(OrderItem item) {
		items.add(item);
	}

	// Sets the cancel on this object only; the database row is changed by OrderRepository.cancelIfPending
	public void markCancelled(CancelledBy cancelledBy) {
		this.status = OrderStatus.CANCELLED;
		this.cancelledBy = cancelledBy;
	}

	// Sets the confirmed on this object only; the database row is changed by OrderRepository.confirmIfPending
	public void markConfirmed() {
		this.status = OrderStatus.CONFIRMED;
	}
}
