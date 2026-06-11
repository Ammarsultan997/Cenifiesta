package com.simplilearn.capstone2.entity;

import javax.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonManagedReference;

@Entity
public class OrderDetail {

	@Id
	@GeneratedValue(strategy = GenerationType.AUTO)
	private Integer orderId;
	private String orderFullname;
	private String orderFullAddress;
	private String orderContactNumber;
	private String orderAlternateNumber;
	/** Email for ticket and booking notifications (from checkout). */
	private String contactEmail;
	private String orderStatus;
	private double orderAmount;

	@OneToOne
	private MovieTickets movieTicket;

	@OneToOne
	private User user;

	@ManyToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
	@JoinTable(name = "order_detail_seats",
			joinColumns = @JoinColumn(name = "order_id"),
			inverseJoinColumns = @JoinColumn(name = "seat_id"))
	@JsonManagedReference
	private List<Seat> seats = new ArrayList<>();

	@OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
	@JsonManagedReference
	private List<Payment> payments;

	private String transactionId;

	@Lob
	private String qrCodeImageBase64;

	private LocalDateTime orderDate;

	/** False when the booking was voided (e.g. admin canceled / demoted to pending after payment, user cancel, expiry). */
	@Column(nullable = false)
	private boolean ticketActive = true;

	// Constructors
	public OrderDetail() {}

	public OrderDetail(String orderFullname, String orderFullAddress, String orderContactNumber,
					   String orderAlternateNumber, String orderStatus, double orderAmount,
					   MovieTickets movieTicket, User user, String transactionId) {
		this.orderFullname = orderFullname;
		this.orderFullAddress = orderFullAddress;
		this.orderContactNumber = orderContactNumber;
		this.orderAlternateNumber = orderAlternateNumber;
		this.orderStatus = orderStatus;
		this.orderAmount = orderAmount;
		this.movieTicket = movieTicket;
		this.user = user;
		this.transactionId = transactionId;
	}

	// Getters and Setters
	public Integer getOrderId() { return orderId; }
	public void setOrderId(Integer orderId) { this.orderId = orderId; }
	public String getOrderFullname() { return orderFullname; }
	public void setOrderFullname(String orderFullname) { this.orderFullname = orderFullname; }
	public String getOrderFullAddress() { return orderFullAddress; }
	public void setOrderFullAddress(String orderFullAddress) { this.orderFullAddress = orderFullAddress; }
	public String getOrderContactNumber() { return orderContactNumber; }
	public void setOrderContactNumber(String orderContactNumber) { this.orderContactNumber = orderContactNumber; }
	public String getOrderAlternateNumber() { return orderAlternateNumber; }
	public void setOrderAlternateNumber(String orderAlternateNumber) { this.orderAlternateNumber = orderAlternateNumber; }
	public String getContactEmail() { return contactEmail; }
	public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }
	public String getOrderStatus() { return orderStatus; }
	public void setOrderStatus(String orderStatus) { this.orderStatus = orderStatus; }
	public double getOrderAmount() { return orderAmount; }
	public void setOrderAmount(double orderAmount) { this.orderAmount = orderAmount; }
	public MovieTickets getMovieTicket() { return movieTicket; }
	public void setMovieTicket(MovieTickets movieTicket) { this.movieTicket = movieTicket; }
	public User getUser() { return user; }
	public void setUser(User user) { this.user = user; }
	public List<Seat> getSeats() { return seats; }
	public void setSeats(List<Seat> seats) { this.seats = seats; }
	public List<Payment> getPayments() { return payments; }
	public void setPayments(List<Payment> payments) { this.payments = payments; }
	public String getTransactionId() { return transactionId; }
	public void setTransactionId(String transactionId) { this.transactionId = transactionId; }
	public String getQrCodeImageBase64() { return qrCodeImageBase64; }
	public void setQrCodeImageBase64(String qrCodeImageBase64) { this.qrCodeImageBase64 = qrCodeImageBase64; }
	public LocalDateTime getOrderDate() { return orderDate; }
	public void setOrderDate(LocalDateTime orderDate) { this.orderDate = orderDate; }
	public boolean isTicketActive() { return ticketActive; }
	public void setTicketActive(boolean ticketActive) { this.ticketActive = ticketActive; }

	/**
	 * Whether this order still blocks seats for its showtime on the map and in place-order checks.
	 * {@link com.simplilearn.capstone2.service.OrderDetailService#expirePendingOrdersOlderThanThreshold()} eventually
	 * cancels expired pendings; this method matches that rule so stale pendings do not look "sold" forever.
	 */
	public boolean holdsSeatsForThisShowtime(LocalDateTime now, int pendingPaymentExpiryMinutes) {
		if ("Completed".equals(orderStatus)) {
			return true;
		}
		if (!"Pending".equals(orderStatus)) {
			return false;
		}
		if (!ticketActive) {
			return false;
		}
		if (orderDate == null) {
			return true;
		}
		LocalDateTime paymentWindowStart = now.minusMinutes(pendingPaymentExpiryMinutes);
		return !orderDate.isBefore(paymentWindowStart);
	}
}