package com.simplilearn.capstone2.entity;

import java.util.List;

public class OrderInput {

	private String fullName;
	private String fullAddress;
	private String contactNumber;
	private String alternateContactNumber;
	/** Required: address used for booking confirmation and ticket emails. */
	private String contactEmail;
	private List<OrderTicketQuantity> orderTicketQuantity;
	private List<Integer> seatIds;
	private String transactionId;

	// Getters and Setters
	public String getFullName() { return fullName; }
	public void setFullName(String fullName) { this.fullName = fullName; }
	public String getFullAddress() { return fullAddress; }
	public void setFullAddress(String fullAddress) { this.fullAddress = fullAddress; }
	public String getContactNumber() { return contactNumber; }
	public void setContactNumber(String contactNumber) { this.contactNumber = contactNumber; }
	public String getAlternateContactNumber() { return alternateContactNumber; }
	public void setAlternateContactNumber(String alternateContactNumber) { this.alternateContactNumber = alternateContactNumber; }
	public String getContactEmail() { return contactEmail; }
	public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }
	public List<OrderTicketQuantity> getOrderTicketQuantity() { return orderTicketQuantity; }
	public void setOrderTicketQuantity(List<OrderTicketQuantity> orderTicketQuantity) { this.orderTicketQuantity = orderTicketQuantity; }
	public List<Integer> getSeatIds() { return seatIds; }
	public void setSeatIds(List<Integer> seatIds) { this.seatIds = seatIds; }
	public String getTransactionId() { return transactionId; }
	public void setTransactionId(String transactionId) { this.transactionId = transactionId; }
}