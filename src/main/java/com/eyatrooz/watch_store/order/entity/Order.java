package com.eyatrooz.watch_store.order.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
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

	// Two requests changing this order at once: only the first save wins
	@Version
	@Column(nullable = false)
	private Long version;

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

	public void addOrderItem(OrderItem item) {
		items.add(item);
	}

	// The customer or guest cancels in the cancel window: only a PENDING order
	public void cancelByCustomer() {
		requireStatus(OrderStatus.PENDING, "This order can no longer be cancelled");
		this.status = OrderStatus.CANCELLED;
		this.cancelledBy = CancelledBy.CUSTOMER;
	}

	// The owner cancels: only a CONFIRMED order
	public void cancelByOwner() {
		requireStatus(OrderStatus.CONFIRMED, "This order can no longer be cancelled");
		this.status = OrderStatus.CANCELLED;
		this.cancelledBy = CancelledBy.OWNER;
	}

	// The customer, the guest or the auto-confirm job confirms: only a PENDING order
	public void confirm() {
		requireStatus(OrderStatus.PENDING, "This order can no longer be confirmed");
		this.status = OrderStatus.CONFIRMED;

		// Each watch in the order counts as sold
		for (OrderItem item : items) {
			item.getProduct().addSold(item.getQuantity());
		}
	}

	// The owner sends the order out: only a CONFIRMED order
	public void sendOutForDelivery() {
		requireStatus(OrderStatus.CONFIRMED, "This order can't be sent out for delivery");
		this.status = OrderStatus.OUT_FOR_DELIVERY;
	}

	// The owner marks the order delivered: only an OUT_FOR_DELIVERY order
	public void markDelivered() {
		requireStatus(OrderStatus.OUT_FOR_DELIVERY, "This order can't be marked as delivered");
		this.status = OrderStatus.DELIVERED;
	}

	// The email to write to: the customer's account email, or the guest's checkout email
	public String contactEmail() {
		return user != null ? user.getEmail() : guestEmail;
	}

	// A guest order has no user
	public boolean isGuest() {
		return user == null;
	}

	private void requireStatus(OrderStatus expected, String message) {
		if (this.status != expected)
			throw new ApiException(ErrorType.INVALID_STATUS_TRANSITION, message);
	}

	@PrePersist
	void onCreate() {
		createdAt = Instant.now();
	}
}
