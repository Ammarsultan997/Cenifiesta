package com.simplilearn.capstone2.controller;

import com.simplilearn.capstone2.entity.OrderDetail;
import com.simplilearn.capstone2.entity.OrderInput;
import com.simplilearn.capstone2.exception.BadRequestException;
import com.simplilearn.capstone2.security.SecurityRoles;
import com.simplilearn.capstone2.service.OrderDetailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
public class OrderDetailController {

	@Autowired
	private OrderDetailService orderDetailService;

	@PreAuthorize(SecurityRoles.IS_CUSTOMER_OR_STAFF)
	@PostMapping("/place/order")
	public Integer placeOrder(@RequestBody OrderInput orderInput) {
		return orderDetailService.placeOrder(orderInput, true);
	}

	@PreAuthorize(SecurityRoles.IS_CUSTOMER_OR_STAFF)
	@PostMapping("/update/order/{orderId}")
	public void updateOrder(@PathVariable(name = "orderId") Integer orderId,
							@RequestBody OrderUpdateRequest updateRequest) {
		orderDetailService.updateOrder(orderId, updateRequest.getTransactionId(), updateRequest.getStatus());
	}

	@PreAuthorize(SecurityRoles.IS_CUSTOMER_OR_STAFF)
	@GetMapping("/getOrderDetails")
	public List<OrderDetail> getOrderDetails() {
		return orderDetailService.getOrderDetails();
	}

	@PreAuthorize(SecurityRoles.IS_CUSTOMER_OR_STAFF)
	@GetMapping("/getOrderDetails/search")
	public List<OrderDetail> searchMyOrderDetails(
			@RequestParam(required = false) String orderIdContains,
			@RequestParam(required = false) String status,
			@RequestParam(required = false) String movieName,
			@RequestParam(required = false) String orderDay,
			@RequestParam(required = false) String showDay,
			@RequestParam(required = false) Integer minSeats,
			@RequestParam(required = false) Integer maxSeats) {
		LocalDateTime orderFrom = null;
		LocalDateTime orderTo = null;
		if (orderDay != null && !orderDay.isBlank()) {
			try {
				String d = orderDay.trim();
				orderFrom = LocalDateTime.parse(d + "T00:00:00");
				orderTo = LocalDateTime.parse(d + "T23:59:59");
			} catch (Exception e) {
				throw new BadRequestException("Invalid orderDay; use YYYY-MM-DD.");
			}
		}
		LocalDateTime showFrom = null;
		LocalDateTime showTo = null;
		if (showDay != null && !showDay.isBlank()) {
			try {
				String d = showDay.trim();
				showFrom = LocalDateTime.parse(d + "T00:00:00");
				showTo = LocalDateTime.parse(d + "T23:59:59");
			} catch (Exception e) {
				throw new BadRequestException("Invalid showDay; use YYYY-MM-DD.");
			}
		}
		return orderDetailService.searchMyOrdersForCurrentUser(status, movieName, orderFrom, orderTo, showFrom, showTo,
				orderIdContains, minSeats, maxSeats);
	}

	@PreAuthorize(SecurityRoles.IS_STAFF)
	@GetMapping("/getAllOrderDetails/{status}")
	public List<OrderDetail> getAllOrderDetails(@PathVariable(name = "status") String status) {
		return orderDetailService.getAllOrderDetails(status);
	}

	@PreAuthorize(SecurityRoles.IS_STAFF)
	@GetMapping("/admin/orders/search")
	public List<OrderDetail> searchOrders(
			@RequestParam(required = false) Integer orderId,
			@RequestParam(required = false) String userName,
			@RequestParam(required = false) String status,
			@RequestParam(required = false) String from,
			@RequestParam(required = false) String to) {
		LocalDateTime fromDate = null;
		LocalDateTime toDate = null;
		if (from != null && !from.isEmpty()) {
			try {
				fromDate = LocalDateTime.parse(from + "T00:00:00");
			} catch (Exception e) {
				fromDate = LocalDateTime.parse(from, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
			}
		}
		if (to != null && !to.isEmpty()) {
			try {
				toDate = LocalDateTime.parse(to + "T23:59:59");
			} catch (Exception e) {
				toDate = LocalDateTime.parse(to, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
			}
		}
		return orderDetailService.searchOrders(orderId, userName, status, fromDate, toDate);
	}

	@PreAuthorize(SecurityRoles.IS_CUSTOMER_OR_STAFF)
	@PostMapping("/cancelOrder/{orderId}")
	public void cancelOrder(@PathVariable(name = "orderId") Integer orderId) {
		orderDetailService.cancelOrder(orderId);
	}

	@PreAuthorize(SecurityRoles.IS_STAFF)
	@PostMapping("/admin/update/order/{orderId}")
	public OrderDetail updateOrderStatus(@PathVariable(name = "orderId") Integer orderId,
								  @RequestBody OrderStatusUpdateRequest statusUpdateRequest) {
		return orderDetailService.updateOrderStatus(orderId, statusUpdateRequest.getStatus());
	}
}

class OrderUpdateRequest {
	private String transactionId;
	private String status;

	public String getTransactionId() {
		return transactionId;
	}

	public void setTransactionId(String transactionId) {
		this.transactionId = transactionId;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}
}

class OrderStatusUpdateRequest {
	private String status;

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}
}