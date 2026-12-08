package com.eyatrooz.watch_store.product.entity;

import java.math.BigDecimal;

import com.eyatrooz.watch_store.product.enums.Gender;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.eyatrooz.watch_store.product.enums.Movement;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "products")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Setter
	@Column(nullable = false)
	private String name;

	@Setter
	@Column(nullable = false, length = 100)
	private String brand;

    @Setter
    @Column(name = "is_hidden", nullable = false)
    private boolean isHidden;

	@Setter
	@Column(nullable = false, precision = 10, scale = 2)
	private BigDecimal price;

	@Setter
	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 20)
	private Movement movement;

    @Setter
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "gender", length = 10, nullable = false)
    private Gender gender;

	@Setter
	@Column(nullable = false, length = 50)
	private String color;

	@Setter
	@Column(name = "case_size", nullable = false, precision = 4, scale = 1)
	private BigDecimal caseSize;

	// Text the owner may write about the watch; null when there is none
	@Setter
	@Column(length = 1000)
	private String details;

    private Product(
            String name, String brand,
            BigDecimal price, Gender gender,
            Movement movement, String color, BigDecimal caseSize, String details)
    {
        this.name = name;
        this.brand = brand;
        this.price = price;
        this.gender = gender;
        this.movement = movement;
        this.color = color;
        this.caseSize = caseSize;
        this.details = details;
    }

    public static Product create(
            String name, String brand,
            BigDecimal price,Gender gender,
            Movement movement, String color, BigDecimal caseSize, String details) {
        return new Product(name, brand, price, gender, movement, color, caseSize, details);
    }

	// Watches sold; goes up when an order is confirmed, never goes down
	@Column(name = "sold_count", nullable = false)
	private int soldCount;


    @Column(name = "signature", nullable = false)
    private boolean signature = false;

	// Adds the sold quantity of a confirmed order
	public void addSold(int quantity) {
		this.soldCount += quantity;
	}

    public void makeSignature(){
        this.signature = true;
    }

    public void removeSignature(){
        this.signature = false;
    }

}
