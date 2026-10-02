package com.eyatrooz.watch_store.product.entity;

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
@Table(name = "inventory")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Inventory {

	@Id
	@Column(name = "product_id")
	private Long productId;

	@MapsId
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "product_id")
	private Product product;

	@Setter
	@Column(nullable = false)
	private int quantity;

	private Inventory(Product product, int quantity) {
		this.product = product;
		this.quantity = quantity;
	}

	public static Inventory create(Product product, int quantity) {
		return new Inventory(product, quantity);
	}
}
