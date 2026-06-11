package com.simplilearn.capstone2.controller;

import com.simplilearn.capstone2.entity.Payment;
import com.simplilearn.capstone2.security.SecurityRoles;
import com.simplilearn.capstone2.service.PaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/payments")
public class PaymentController {

	@Autowired
	private PaymentService paymentService;

	@PreAuthorize(SecurityRoles.IS_CUSTOMER_OR_STAFF)
	@GetMapping("/by-order/{orderId}")
	public List<Payment> getPaymentsByOrder(@PathVariable Integer orderId) {
		return paymentService.getPaymentsByOrderId(orderId);
	}

	@PreAuthorize(SecurityRoles.IS_STAFF)
	@GetMapping("/admin/all")
	public List<Payment> getAllPayments() {
		return paymentService.getAllPayments();
	}
}
