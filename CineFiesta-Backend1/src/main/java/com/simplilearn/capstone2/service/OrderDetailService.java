package com.simplilearn.capstone2.service;

import com.simplilearn.capstone2.configuration.JwtRequestFilter;
import com.simplilearn.capstone2.dao.*;
import com.simplilearn.capstone2.entity.*;
import com.simplilearn.capstone2.exception.BadRequestException;
import com.simplilearn.capstone2.exception.BookingException;
import com.simplilearn.capstone2.exception.ResourceNotFoundException;
import com.simplilearn.capstone2.exception.UnauthorizedException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import com.google.zxing.WriterException;

@Service
public class OrderDetailService {

	private static final String ORDER_PENDING = "Pending";
	private static final String ORDER_COMPLETED = "Completed";
	private static final String ORDER_CANCELED = "Canceled";
	private static final List<String> VALID_STATUSES = List.of(ORDER_PENDING, ORDER_COMPLETED, ORDER_CANCELED);

	private static final Pattern CONTACT_EMAIL_PATTERN = Pattern.compile("^[\\w.+-]+@[\\w.-]+\\.[a-zA-Z]{2,}$");

	@org.springframework.beans.factory.annotation.Value("${app.order.cancel-before-showtime-hours:2}")
	private int cancelBeforeShowtimeHours;

	@org.springframework.beans.factory.annotation.Value("${app.order.max-seats-per-order:10}")
	private int maxSeatsPerOrder;

	@org.springframework.beans.factory.annotation.Value("${app.order.pending-expiry-minutes:5}")
	private int pendingExpiryMinutes;

	@Autowired
	private OrderDetailDao orderDetailDao;
	@Autowired
	private MovieTicketDao mtDao;
	@Autowired
	private UserDao userDao;
	@Autowired
	private CartDao cartDao;
	@Autowired
	private SeatDao seatDao;
	@Autowired
	private SeatService seatService;
	@Autowired
	private QrCodeService qrCodeService;
	@Autowired
	private PaymentDao paymentDao;
	@Autowired
	private BookingEmailService bookingEmailService;

	@PersistenceContext
	private EntityManager entityManager;

	@Transactional
	public Integer placeOrder(OrderInput orderInput, boolean isSingleTicketCheckout) {
		List<OrderTicketQuantity> ticketQuantityList = orderInput.getOrderTicketQuantity();
		List<Integer> seatIds = orderInput.getSeatIds();

		if (ticketQuantityList.isEmpty()) {
			throw new BadRequestException("No tickets specified in order.");
		}
		if (ticketQuantityList.size() > 1) {
			throw new BadRequestException("Only one showtime per order is supported; please submit one showtime at a time.");
		}
		if (orderInput.getFullName() == null || orderInput.getFullName().isEmpty()) {
			throw new BadRequestException("Full name is required.");
		}
		if (orderInput.getFullAddress() == null || orderInput.getFullAddress().isEmpty()) {
			throw new BadRequestException("Full address is required.");
		}
		if (orderInput.getContactNumber() == null || orderInput.getContactNumber().isEmpty()) {
			throw new BadRequestException("Contact number is required.");
		}
		validateContactEmail(orderInput.getContactEmail());

		OrderTicketQuantity o = ticketQuantityList.get(0);
		int quantity = (o.getQuantity() != null && o.getQuantity() > 0) ? o.getQuantity() : 1;
		if (seatIds == null || seatIds.size() != quantity) {
			throw new BadRequestException("Number of seats must match quantity.");
		}
		if (seatIds.size() > maxSeatsPerOrder) {
			throw new BadRequestException("Maximum " + maxSeatsPerOrder + " seats per order.");
		}

		String currentUser = JwtRequestFilter.CURRENT_USER;
		User user = userDao.findById(currentUser).orElseThrow(() -> new ResourceNotFoundException("User not found."));

		MovieTickets movieTicket;
		try {
			movieTicket = mtDao.findByIdForUpdate(o.getTicketId()).orElseThrow(() -> new ResourceNotFoundException("Ticket not found."));
		} catch (PessimisticLockingFailureException e) {
			throw new BookingException("This showtime is busy right now (another booking is being processed). Please try again in a few seconds.");
		}
		if (movieTicket.getShowTime() != null && movieTicket.getShowTime().isBefore(LocalDateTime.now())) {
			throw new BadRequestException("This showtime has already passed.");
		}

		LocalDateTime now = LocalDateTime.now();
		int ticketId = movieTicket.getTicketId();
		Set<Integer> requestedSeatIds = new HashSet<>(seatIds);

		List<OrderDetail> myPending = orderDetailDao.findByMovieTicket_TicketIdAndUser_UserNameAndOrderStatus(
				ticketId, currentUser, ORDER_PENDING);
		for (OrderDetail p : myPending) {
			if (!p.holdsSeatsForThisShowtime(now, pendingExpiryMinutes)) {
				continue;
			}
			Set<Integer> existingSeatIds = p.getSeats() == null ? Set.of() : p.getSeats().stream()
					.filter(s -> s != null)
					.map(Seat::getSeatId)
					.collect(Collectors.toSet());
			if (existingSeatIds.equals(requestedSeatIds)) {
				return p.getOrderId();
			}
			throw new BadRequestException("You already have an unpaid order for this showtime (order #" + p.getOrderId()
					+ "). Complete payment from My Orders or cancel it before placing another booking.");
		}

		double totalPrice = movieTicket.getDiscountedPrice() * seatIds.size();

		List<OrderDetail> existingOrders = orderDetailDao.findByMovieTicket_TicketIdAndOrderStatusIn(
				ticketId, List.of(ORDER_PENDING, ORDER_COMPLETED));
		Set<Integer> alreadyTakenSeatIds = new HashSet<>();
		for (OrderDetail existing : existingOrders) {
			if (!existing.holdsSeatsForThisShowtime(now, pendingExpiryMinutes)) {
				continue;
			}
			if (existing.getSeats() != null) {
				for (Seat seat : existing.getSeats()) {
					if (seat != null) alreadyTakenSeatIds.add(seat.getSeatId());
				}
			}
		}
		for (Integer seatId : seatIds) {
			if (alreadyTakenSeatIds.contains(seatId)) {
				throw new BookingException("One or more seats are already taken for this showtime. Please choose different seats.");
			}
		}

		OrderDetail orderDetail = new OrderDetail(
				orderInput.getFullName(),
				orderInput.getFullAddress(),
				orderInput.getContactNumber(),
				orderInput.getAlternateContactNumber(),
				ORDER_PENDING,
				totalPrice,
				movieTicket,
				user,
				orderInput.getTransactionId()
		);
		orderDetail.setOrderDate(LocalDateTime.now());

		List<Seat> selectedSeats = new ArrayList<>();
		Integer ticketSalleId = movieTicket.getSalle() != null ? movieTicket.getSalle().getSalleId() : null;
		for (Integer seatId : seatIds) {
			Seat seat = seatDao.findById(seatId).orElseThrow(() -> new ResourceNotFoundException("Seat not found."));
			if (ticketSalleId != null && (seat.getSalle() == null || seat.getSalle().getSalleId() != ticketSalleId)) {
				throw new BadRequestException("Seat does not belong to this showtime's screen.");
			}
			if (!Seat.STATE_RESERVED.equals(seat.getSeatState()) || !currentUser.equals(seat.getReservedByUserName())) {
				throw new BookingException("Seats no longer reserved for you. Please select seats again.");
			}
			selectedSeats.add(seat);
		}

		orderDetail.setContactEmail(orderInput.getContactEmail().trim());
		orderDetail.setTicketActive(true);

		OrderDetail savedOrder = orderDetailDao.save(orderDetail);
		Integer orderId = savedOrder.getOrderId();
		savedOrder.setSeats(selectedSeats);
		seatService.bookSeats(selectedSeats, savedOrder);

		Payment payment = new Payment(savedOrder, totalPrice, "Pending");
		paymentDao.save(payment);

		orderDetailDao.save(savedOrder);

		List<Cart> cartItems = cartDao.findByUser(user);
		Cart cartItemToDelete = cartItems.stream()
				.filter(cart -> cart.getMovieTicket().getTicketId() == o.getTicketId())
				.findFirst()
				.orElse(null);
		if (cartItemToDelete != null) {
			cartDao.deleteById(cartItemToDelete.getCartId());
		}

		bookingEmailService.sendOrderPending(savedOrder);
		return orderId;
	}

	private void validateContactEmail(String email) {
		if (email == null || email.isBlank()) {
			throw new BadRequestException("Email is required for booking confirmations and your ticket copy.");
		}
		if (!CONTACT_EMAIL_PATTERN.matcher(email.trim()).matches()) {
			throw new BadRequestException("Please enter a valid email address.");
		}
	}

	@Transactional
	public void updateOrder(Integer orderId, String transactionId, String status) {
		OrderDetail orderDetail = orderDetailDao.findDetailedById(orderId).orElseThrow(() -> new ResourceNotFoundException("Order not found."));
		String payer = JwtRequestFilter.CURRENT_USER;
		if (!orderDetail.getUser().getUserName().equals(payer)) {
			throw new UnauthorizedException("You are not authorized to pay for this order.");
		}
		if (ORDER_COMPLETED.equals(orderDetail.getOrderStatus())) {
			return;
		}
		if (!ORDER_COMPLETED.equals(status)) {
			throw new BadRequestException("Invalid payment update; only completing a pending order is supported.");
		}
		if (ORDER_CANCELED.equals(orderDetail.getOrderStatus())) {
			throw new BadRequestException("Cannot pay for a canceled order.");
		}
		if (!ORDER_PENDING.equals(orderDetail.getOrderStatus())) {
			throw new BadRequestException("Only pending orders can be paid.");
		}
		if (!orderDetail.isTicketActive()) {
			throw new BadRequestException("This order is no longer open for payment.");
		}
		String previousStatus = orderDetail.getOrderStatus();
		orderDetail.setTransactionId(transactionId);
		orderDetail.setOrderStatus(status);
		if (ORDER_COMPLETED.equals(status)) {
			orderDetail.setTicketActive(true);
			List<Payment> payments = paymentDao.findByOrder(orderDetail);
			Payment paymentToUpdate = payments.isEmpty() ? null : payments.get(0);
			if (paymentToUpdate != null) {
				paymentToUpdate.setPaymentStatus("Completed");
				paymentToUpdate.setTransactionId(transactionId);
				paymentToUpdate.setPaymentMethod("MOCK");
				paymentToUpdate.setPaymentDate(LocalDateTime.now());
				paymentDao.save(paymentToUpdate);
			} else {
				Payment newPayment = new Payment(orderDetail, orderDetail.getOrderAmount(), "Completed");
				newPayment.setTransactionId(transactionId);
				newPayment.setPaymentMethod("MOCK");
				newPayment.setPaymentDate(LocalDateTime.now());
				paymentDao.save(newPayment);
			}
			if (orderDetail.getQrCodeImageBase64() == null || orderDetail.getQrCodeImageBase64().isEmpty()) {
				try {
					String base64 = qrCodeService.generateQrCodeBase64(orderDetail);
					orderDetail.setQrCodeImageBase64(base64);
				} catch (WriterException | IOException e) {
					throw new RuntimeException("Failed to generate QR code for order.", e);
				}
			}
		}
		orderDetailDao.save(orderDetail);
		if (ORDER_COMPLETED.equals(status) && !ORDER_COMPLETED.equals(previousStatus)) {
			if (orderDetail.getSeats() != null) orderDetail.getSeats().size();
			bookingEmailService.sendOrderConfirmedWithTicket(orderDetail);
		}
	}

	public List<OrderDetail> getAllOrderDetails(String status) {
		List<OrderDetail> orderDetails = new ArrayList<>();
		if (status.equals("All")) {
			orderDetailDao.findAll().forEach(orderDetails::add);
		} else {
			orderDetailDao.findByOrderStatus(status).forEach(orderDetails::add);
		}
		return orderDetails;
	}

	public List<OrderDetail> searchOrders(Integer orderId, String userName, String status, LocalDateTime from, LocalDateTime to) {
		return orderDetailDao.searchOrders(orderId, userName, (status == null || status.isEmpty() || "All".equals(status) ? null : status), from, to);
	}

	public List<OrderDetail> getOrderDetails() {
		String currentUser = JwtRequestFilter.CURRENT_USER;
		userDao.findById(currentUser).orElseThrow(() -> new ResourceNotFoundException("User not found."));
		return orderDetailDao.findByUserNameWithSeatsFetched(currentUser);
	}

	@Transactional(readOnly = true)
	public List<OrderDetail> searchMyOrders(String userName, String status, String movieContains,
			LocalDateTime orderFrom, LocalDateTime orderTo, LocalDateTime showFrom, LocalDateTime showTo,
			String orderIdContains, Integer minSeats, Integer maxSeats) {
		userDao.findById(userName).orElseThrow(() -> new ResourceNotFoundException("User not found."));
		if (status != null && !status.isEmpty() && !"All".equals(status) && !VALID_STATUSES.contains(status)) {
			throw new BadRequestException("Invalid status filter.");
		}
		StringBuilder jpql = new StringBuilder(
				"SELECT DISTINCT o FROM OrderDetail o "
						+ "LEFT JOIN FETCH o.seats "
						+ "LEFT JOIN FETCH o.movieTicket mt "
						+ "LEFT JOIN FETCH mt.film f "
						+ "LEFT JOIN FETCH mt.salle sa "
						+ "LEFT JOIN FETCH sa.branch br "
						+ "WHERE o.user.userName = :userName ");
		Map<String, Object> params = new HashMap<>();
		params.put("userName", userName);
		if (status != null && !status.isEmpty() && !"All".equals(status)) {
			jpql.append("AND o.orderStatus = :orderStatus ");
			params.put("orderStatus", status);
		}
		if (movieContains != null && !movieContains.trim().isEmpty()) {
			jpql.append("AND LOWER(f.movieName) LIKE :movieLike ");
			params.put("movieLike", "%" + movieContains.trim().toLowerCase() + "%");
		}
		if (orderFrom != null) {
			jpql.append("AND o.orderDate >= :orderFrom ");
			params.put("orderFrom", orderFrom);
		}
		if (orderTo != null) {
			jpql.append("AND o.orderDate <= :orderTo ");
			params.put("orderTo", orderTo);
		}
		if (showFrom != null) {
			jpql.append("AND mt.showTime >= :showFrom ");
			params.put("showFrom", showFrom);
		}
		if (showTo != null) {
			jpql.append("AND mt.showTime <= :showTo ");
			params.put("showTo", showTo);
		}
		jpql.append("ORDER BY o.orderId DESC");
		TypedQuery<OrderDetail> q = entityManager.createQuery(jpql.toString(), OrderDetail.class);
		for (Map.Entry<String, Object> e : params.entrySet()) {
			q.setParameter(e.getKey(), e.getValue());
		}
		List<OrderDetail> rows = q.getResultList();
		String idFrag = orderIdContains != null ? orderIdContains.trim() : "";
		if (!idFrag.isEmpty()) {
			rows = rows.stream()
					.filter(o -> String.valueOf(o.getOrderId()).contains(idFrag))
					.collect(Collectors.toList());
		}
		if (minSeats != null || maxSeats != null) {
			rows = rows.stream().filter(o -> {
				int n = o.getSeats() != null ? o.getSeats().size() : 0;
				if (minSeats != null && n < minSeats) {
					return false;
				}
				if (maxSeats != null && n > maxSeats) {
					return false;
				}
				return true;
			}).collect(Collectors.toList());
		}
		return rows;
	}

	@Transactional(readOnly = true)
	public List<OrderDetail> searchMyOrdersForCurrentUser(String status, String movieContains,
			LocalDateTime orderFrom, LocalDateTime orderTo, LocalDateTime showFrom, LocalDateTime showTo,
			String orderIdContains, Integer minSeats, Integer maxSeats) {
		return searchMyOrders(JwtRequestFilter.CURRENT_USER, status, movieContains, orderFrom, orderTo, showFrom,
				showTo, orderIdContains, minSeats, maxSeats);
	}

	@Transactional
	public void cancelOrder(Integer orderId) {
		OrderDetail orderDetail = orderDetailDao.findDetailedById(orderId).orElseThrow(() -> new ResourceNotFoundException("Order not found."));
		if (!orderDetail.getUser().getUserName().equals(JwtRequestFilter.CURRENT_USER)) {
			throw new UnauthorizedException("You are not authorized to cancel this order.");
		}
		if (ORDER_CANCELED.equals(orderDetail.getOrderStatus())) {
			throw new BadRequestException("This order is already canceled.");
		}
		if (!orderDetail.isTicketActive()) {
			throw new BadRequestException("This booking is no longer active; it cannot be canceled from your account.");
		}
		if (orderDetail.getMovieTicket() != null && orderDetail.getMovieTicket().getShowTime() != null) {
			LocalDateTime showTime = orderDetail.getMovieTicket().getShowTime();
			if (showTime.isBefore(LocalDateTime.now())) {
				throw new BadRequestException("Cannot cancel; showtime has already passed.");
			}
			if (showTime.isBefore(LocalDateTime.now().plusHours(cancelBeforeShowtimeHours))) {
				throw new BadRequestException("Cancellation not allowed within " + cancelBeforeShowtimeHours + " hour(s) of showtime.");
			}
		}
		orderDetail.setOrderStatus(ORDER_CANCELED);
		deactivateTicketAndRefund(orderDetail);
		bookingEmailService.sendOrderCanceled(orderDetail, BookingEmailService.CancelReason.USER);
		clearSeatsForOrder(orderDetail);
		orderDetailDao.save(orderDetail);
	}

	@Transactional
	public OrderDetail updateOrderStatus(Integer orderId, String status) {
		if (!VALID_STATUSES.contains(status)) {
			throw new BadRequestException("Invalid status: " + status);
		}
		OrderDetail orderDetail = orderDetailDao.findDetailedById(orderId).orElseThrow(() -> new ResourceNotFoundException("Order not found."));
		String previous = orderDetail.getOrderStatus();
		orderDetail.setOrderStatus(status);

		boolean becameCanceled = ORDER_CANCELED.equals(status) && !ORDER_CANCELED.equals(previous);
		boolean demotedToPending = ORDER_PENDING.equals(status) && ORDER_COMPLETED.equals(previous);

		if (becameCanceled) {
			deactivateTicketAndRefund(orderDetail);
			bookingEmailService.sendOrderCanceled(orderDetail, BookingEmailService.CancelReason.ADMIN);
			clearSeatsForOrder(orderDetail);
		} else if (demotedToPending) {
			deactivateTicketAndRefund(orderDetail);
			bookingEmailService.sendOrderRevertedToPendingByAdmin(orderDetail);
			clearSeatsForOrder(orderDetail);
		}

		if (ORDER_COMPLETED.equals(status) && !ORDER_COMPLETED.equals(previous)) {
			orderDetail.setTicketActive(true);
			if (orderDetail.getQrCodeImageBase64() == null || orderDetail.getQrCodeImageBase64().isEmpty()) {
				try {
					orderDetail.setQrCodeImageBase64(qrCodeService.generateQrCodeBase64(orderDetail));
				} catch (WriterException | IOException e) {
					throw new RuntimeException("Failed to generate QR code for order.", e);
				}
			}
		}

		orderDetailDao.save(orderDetail);
		if (ORDER_COMPLETED.equals(status) && !ORDER_COMPLETED.equals(previous)) {
			if (orderDetail.getSeats() != null) orderDetail.getSeats().size();
			bookingEmailService.sendOrderConfirmedWithTicket(orderDetail);
		}
		return orderDetail;
	}

	@Transactional
	public int expirePendingOrdersOlderThanThreshold() {
		LocalDateTime threshold = LocalDateTime.now().minusMinutes(pendingExpiryMinutes);
		List<OrderDetail> toExpire = orderDetailDao.findByOrderStatusAndOrderDateBefore(ORDER_PENDING, threshold);
		int expired = 0;
		for (OrderDetail order : toExpire) {
			if (!order.isTicketActive()) {
				continue;
			}
			order.setOrderStatus(ORDER_CANCELED);
			deactivateTicketAndRefund(order);
			bookingEmailService.sendOrderCanceled(order, BookingEmailService.CancelReason.PAYMENT_EXPIRED);
			clearSeatsForOrder(order);
			orderDetailDao.save(order);
			expired++;
		}
		return expired;
	}

	private void releaseSeatsForOrder(List<Seat> seats) {
		if (seats == null) return;
		for (Seat seat : seats) {
			seat.setSeatState(Seat.STATE_AVAILABLE);
			seat.setReservedAt(null);
			seat.setReservedByUserName(null);
			seatDao.save(seat);
		}
	}

	public void clearSeatsForOrder(OrderDetail order) {
		if (order.getSeats() == null) return;
		releaseSeatsForOrder(order.getSeats());
		order.getSeats().clear();
	}

	private void deactivateTicketAndRefund(OrderDetail orderDetail) {
		orderDetail.setTicketActive(false);
		orderDetail.setQrCodeImageBase64(null);
		refundCompletedPayments(orderDetail);
	}

	private void refundCompletedPayments(OrderDetail orderDetail) {
		List<Payment> payments = paymentDao.findByOrder(orderDetail);
		if (payments == null || payments.isEmpty()) {
			return;
		}
		LocalDateTime now = LocalDateTime.now();
		for (Payment p : payments) {
			if (p == null) {
				continue;
			}
			String ps = p.getPaymentStatus();
			if ("Completed".equalsIgnoreCase(ps)) {
				p.setPaymentStatus("Refunded");
				p.setPaymentDate(now);
				paymentDao.save(p);
			}
		}
	}
}