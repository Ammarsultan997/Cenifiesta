package com.simplilearn.capstone2.service;

import com.simplilearn.capstone2.configuration.JwtRequestFilter;
import com.simplilearn.capstone2.dao.OrderDetailDao;
import com.simplilearn.capstone2.dao.PaymentDao;
import com.simplilearn.capstone2.entity.OrderDetail;
import com.simplilearn.capstone2.entity.Payment;
import com.simplilearn.capstone2.exception.ResourceNotFoundException;
import com.simplilearn.capstone2.exception.UnauthorizedException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Service
public class PaymentService {

	@Autowired
	private PaymentDao paymentDao;
	@Autowired
	private OrderDetailDao orderDetailDao;

	public List<Payment> getPaymentsByOrderId(Integer orderId) {
		OrderDetail order = orderDetailDao.findById(orderId).orElseThrow(() -> new ResourceNotFoundException("Order not found."));
		String currentUser = JwtRequestFilter.CURRENT_USER;
		if (currentUser != null && !order.getUser().getUserName().equals(currentUser)) {
			throw new UnauthorizedException("You are not authorized to view payments for this order.");
		}
		return paymentDao.findByOrder(order);
	}

	public List<Payment> getAllPayments() {
		return StreamSupport.stream(paymentDao.findAll().spliterator(), false).collect(Collectors.toList());
	}
}
