package com.simplilearn.capstone2.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * Represents a payment record for an order. Supports multiple payments per order
 * (e.g. partial payments, refunds) and payment history for a professional audit trail.
 */
@Entity
@Table(name = "payment")
public class Payment {

	@Id
	@GeneratedValue(strategy = GenerationType.AUTO)
	private Integer paymentId;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "order_id", nullable = false)
	@JsonBackReference
	private OrderDetail order;

	private Double amount;

	@Column(name = "payment_status", length = 50)
	private String paymentStatus; // Pending, Completed, Failed, Refunded

	@Column(name = "transaction_id", length = 255)
	private String transactionId;

	@Column(name = "payment_method", length = 50)
	private String paymentMethod; // MOCK, CARD, PAYPAL, etc.

	@Column(name = "payment_date")
	private LocalDateTime paymentDate;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	public Payment() {}

	public Payment(OrderDetail order, Double amount, String paymentStatus) {
		this.order = order;
		this.amount = amount;
		this.paymentStatus = paymentStatus;
		this.createdAt = LocalDateTime.now();
	}

	public Integer getPaymentId() { return paymentId; }
	public void setPaymentId(Integer paymentId) { this.paymentId = paymentId; }
	public OrderDetail getOrder() { return order; }
	public void setOrder(OrderDetail order) { this.order = order; }
	public Double getAmount() { return amount; }
	public void setAmount(Double amount) { this.amount = amount; }
	public String getPaymentStatus() { return paymentStatus; }
	public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
	public String getTransactionId() { return transactionId; }
	public void setTransactionId(String transactionId) { this.transactionId = transactionId; }
	public String getPaymentMethod() { return paymentMethod; }
	public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
	public LocalDateTime getPaymentDate() { return paymentDate; }
	public void setPaymentDate(LocalDateTime paymentDate) { this.paymentDate = paymentDate; }
	public LocalDateTime getCreatedAt() { return createdAt; }
	public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
