package com.simplilearn.capstone2.dao;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.simplilearn.capstone2.entity.OrderDetail;
import com.simplilearn.capstone2.entity.User;

@Repository
public interface OrderDetailDao extends CrudRepository<OrderDetail, Integer> {

	public List<OrderDetail> findByUser(User user);

	/** User's orders with seats loaded (for client list, search-by-seats, and totals). */
	@Query("SELECT DISTINCT o FROM OrderDetail o LEFT JOIN FETCH o.seats WHERE o.user.userName = :userName ORDER BY o.orderId DESC")
	List<OrderDetail> findByUserNameWithSeatsFetched(@Param("userName") String userName);
	public List<OrderDetail> findByOrderStatus(String status);
	/** Pending orders with orderDate before the given time (for expiry job). */
	public List<OrderDetail> findByOrderStatusAndOrderDateBefore(String orderStatus, java.time.LocalDateTime before);
	public boolean existsByMovieTicket_TicketId(Integer ticketId);
	public List<OrderDetail> findByOrderDateBetween(LocalDateTime start, LocalDateTime end);
	public List<OrderDetail> findByOrderStatusAndOrderDateBetween(String orderStatus, LocalDateTime start, LocalDateTime end);

	List<OrderDetail> findByMovieTicket_TicketIdAndOrderStatus(int ticketId, String orderStatus);

	/** Orders for this showtime with status in the given list (e.g. Pending + Completed = seats taken). Seats are join-fetched for availability checks outside a long-lived session. */
	@Query("SELECT DISTINCT o FROM OrderDetail o LEFT JOIN FETCH o.seats WHERE o.movieTicket.ticketId = :ticketId AND o.orderStatus IN :statuses")
	java.util.List<OrderDetail> findByMovieTicket_TicketIdAndOrderStatusIn(@Param("ticketId") int ticketId, @Param("statuses") java.util.List<String> statuses);

	/** Pending orders for a user on a specific showtime (seats loaded for idempotency checks). */
	@Query("SELECT DISTINCT o FROM OrderDetail o LEFT JOIN FETCH o.seats WHERE o.movieTicket.ticketId = :ticketId AND o.user.userName = :userName AND o.orderStatus = :status")
	java.util.List<OrderDetail> findByMovieTicket_TicketIdAndUser_UserNameAndOrderStatus(
			@Param("ticketId") int ticketId, @Param("userName") String userName, @Param("status") String status);

	/** Completed orders whose showtime falls in [start, end] (for occupancy per salle per day). */
	@Query("SELECT o FROM OrderDetail o WHERE o.orderStatus = :status AND o.movieTicket.showTime >= :start AND o.movieTicket.showTime <= :end")
	List<OrderDetail> findByOrderStatusAndMovieTicket_ShowTimeBetween(@Param("status") String status, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

	@Query("SELECT o FROM OrderDetail o WHERE (:orderId is null OR o.orderId = :orderId) AND (:userName is null OR o.user.userName = :userName) AND (:status is null OR o.orderStatus = :status) AND (:from is null OR o.orderDate >= :from) AND (:to is null OR o.orderDate <= :to)")
	List<OrderDetail> searchOrders(@Param("orderId") Integer orderId, @Param("userName") String userName, @Param("status") String status, @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

	/**
	 * Loads an order with all data needed for ticket emails/QR generation.
	 * Avoids lazy-loading issues when sending email asynchronously.
	 */
	@Query("SELECT DISTINCT o FROM OrderDetail o " +
			"LEFT JOIN FETCH o.seats s " +
			"LEFT JOIN FETCH o.movieTicket mt " +
			"LEFT JOIN FETCH mt.film f " +
			"LEFT JOIN FETCH mt.salle sa " +
			"LEFT JOIN FETCH sa.branch b " +
			"LEFT JOIN FETCH o.user u " +
			"WHERE o.orderId = :orderId")
	java.util.Optional<OrderDetail> findDetailedById(@Param("orderId") Integer orderId);
}
