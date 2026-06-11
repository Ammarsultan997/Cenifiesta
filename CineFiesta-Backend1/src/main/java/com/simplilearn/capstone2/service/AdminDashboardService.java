package com.simplilearn.capstone2.service;

import com.simplilearn.capstone2.dao.FilmDao;
import com.simplilearn.capstone2.dao.FilmReviewDao;
import com.simplilearn.capstone2.dao.MovieTicketDao;
import com.simplilearn.capstone2.dao.OrderDetailDao;
import com.simplilearn.capstone2.dao.SalleDao;
import com.simplilearn.capstone2.entity.MovieTickets;
import com.simplilearn.capstone2.entity.OrderDetail;
import com.simplilearn.capstone2.entity.Salle;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class AdminDashboardService {

	private static final String ORDER_COMPLETED = "Completed";

	@Autowired
	private OrderDetailDao orderDetailDao;
	@Autowired
	private FilmDao filmDao;
	@Autowired
	private SalleDao salleDao;
	@Autowired
	private MovieTicketDao movieTicketDao;
	@Autowired
	private FilmReviewDao filmReviewDao;

	public Map<String, Object> getStats() {
		Map<String, Object> stats = new HashMap<>();
		List<OrderDetail> allOrders = (List<OrderDetail>) orderDetailDao.findAll();
		double totalRevenue = allOrders.stream()
				.filter(o -> ORDER_COMPLETED.equals(o.getOrderStatus()))
				.mapToDouble(OrderDetail::getOrderAmount)
				.sum();
		long totalTicketsSold = allOrders.stream()
				.filter(o -> ORDER_COMPLETED.equals(o.getOrderStatus()))
				.filter(o -> o.getSeats() != null)
				.mapToLong(o -> o.getSeats().size())
				.sum();
		long totalMovies = filmDao.count();
		long totalOrders = orderDetailDao.count();
		stats.put("totalRevenue", totalRevenue);
		stats.put("totalTicketsSold", totalTicketsSold);
		stats.put("totalMovies", totalMovies);
		stats.put("totalOrders", totalOrders);
		return stats;
	}

	public Map<String, Long> getOrdersByStatus() {
		Map<String, Long> byStatus = new HashMap<>();
		for (String status : List.of("Pending", ORDER_COMPLETED, "Canceled")) {
			long count = orderDetailDao.findByOrderStatus(status).size();
			byStatus.put(status, count);
		}
		return byStatus;
	}

	public List<Map<String, Object>> getMoviePerformance() {
		List<OrderDetail> completed = orderDetailDao.findByOrderStatus(ORDER_COMPLETED);
		Map<Integer, Map<String, Object>> byTicket = new LinkedHashMap<>();
		for (OrderDetail o : completed) {
			if (o.getMovieTicket() == null) continue;
			int ticketId = o.getMovieTicket().getTicketId();
			int seatsCount = o.getSeats() != null ? o.getSeats().size() : 0;
			double amount = o.getOrderAmount();
			byTicket.computeIfAbsent(ticketId, k -> {
				Map<String, Object> m = new HashMap<>();
				m.put("ticketId", ticketId);
				m.put("movieName", o.getMovieTicket().getMovieName());
				m.put("ticketsSold", 0);
				m.put("revenue", 0.0);
				return m;
			});
			Map<String, Object> row = byTicket.get(ticketId);
			row.put("ticketsSold", (Integer) row.get("ticketsSold") + seatsCount);
			row.put("revenue", (Double) row.get("revenue") + amount);
		}
		return new ArrayList<>(byTicket.values());
	}

	public double getRevenueByPeriod(LocalDate from, LocalDate to) {
		if (from == null || to == null) return 0.0;
		LocalDateTime fromDate = from.atStartOfDay();
		LocalDateTime toDate = to.atTime(23, 59, 59);
		List<OrderDetail> orders = orderDetailDao.findByOrderStatusAndOrderDateBetween(ORDER_COMPLETED, fromDate, toDate);
		return orders.stream().mapToDouble(OrderDetail::getOrderAmount).sum();
	}

	/**
	 * Occupancy per salle for a given day. Uses Completed orders whose showtime is on that date.
	 * Booked = seat-slots sold; capacity = totalSeats × number of showtimes in that salle on that day.
	 * @param forDate the day to report (default today if null)
	 */
	public List<Map<String, Object>> getSallePerformance(LocalDate forDate) {
		if (forDate == null) {
			forDate = LocalDate.now();
		}
		LocalDateTime dayStart = forDate.atStartOfDay();
		LocalDateTime dayEnd = forDate.atTime(23, 59, 59);

		List<OrderDetail> completedOnDay = orderDetailDao.findByOrderStatusAndMovieTicket_ShowTimeBetween(
				ORDER_COMPLETED, dayStart, dayEnd);

		Map<Integer, Long> bookedPerSalle = new HashMap<>();
		for (OrderDetail o : completedOnDay) {
			if (o.getMovieTicket() == null || o.getMovieTicket().getSalle() == null) continue;
			int salleId = o.getMovieTicket().getSalle().getSalleId();
			int seats = o.getSeats() != null ? o.getSeats().size() : 0;
			bookedPerSalle.merge(salleId, (long) seats, Long::sum);
		}

		List<MovieTickets> showtimesOnDay = movieTicketDao.findByShowTimeBetweenOrderByShowTimeAsc(dayStart, dayEnd);
		Map<Integer, Long> showtimeCountPerSalle = new HashMap<>();
		for (MovieTickets mt : showtimesOnDay) {
			if (mt.getSalle() != null) {
				showtimeCountPerSalle.merge(mt.getSalle().getSalleId(), 1L, Long::sum);
			}
		}

		List<Salle> salles = (List<Salle>) salleDao.findAll();
		List<Map<String, Object>> result = new ArrayList<>();
		for (Salle s : salles) {
			Map<String, Object> m = new HashMap<>();
			m.put("salleId", s.getSalleId());
			m.put("salleName", s.getSalleName());
			m.put("totalSeats", s.getTotalSeats());
			long booked = bookedPerSalle.getOrDefault(s.getSalleId(), 0L);
			long showtimesCount = showtimeCountPerSalle.getOrDefault(s.getSalleId(), 0L);
			long capacitySlots = s.getTotalSeats() * showtimesCount;
			m.put("bookedSeats", booked);
			m.put("showtimesCount", showtimesCount);
			m.put("capacitySlots", capacitySlots);
			double occupancy = capacitySlots > 0 ? (100.0 * booked / capacitySlots) : 0;
			m.put("occupancyPercent", Math.round(occupancy * 100) / 100.0);
			m.put("forDate", forDate.toString());
			result.add(m);
		}
		return result;
	}

	/**
	 * Subscriber review insights: highest/lowest average star rating, most-reviewed title, overall average.
	 */
	public Map<String, Object> getSubscriberReviewInsights() {
		List<Object[]> rows = filmReviewDao.aggregateSubscriberRatingsByFilm();
		Map<String, Object> out = new LinkedHashMap<>();
		out.put("totalSubscriberReviews", 0L);
		out.put("filmsWithReviews", 0);
		out.put("overallAverageStars", null);
		out.put("highestRated", null);
		out.put("lowestRated", null);
		out.put("mostReviewedFilm", null);
		if (rows == null || rows.isEmpty()) {
			return out;
		}
		long totalReviews = 0L;
		double sumWeighted = 0.0;
		List<Map<String, Object>> normalized = new ArrayList<>();
		for (Object[] row : rows) {
			int filmId = ((Number) row[0]).intValue();
			String movieName = (String) row[1];
			double avgStars = ((Number) row[2]).doubleValue();
			long reviewCount = ((Number) row[3]).longValue();
			totalReviews += reviewCount;
			sumWeighted += avgStars * reviewCount;
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("filmId", filmId);
			m.put("movieName", movieName);
			m.put("averageStars", Math.round(avgStars * 100) / 100.0);
			m.put("reviewCount", reviewCount);
			normalized.add(m);
		}
		out.put("totalSubscriberReviews", totalReviews);
		out.put("filmsWithReviews", normalized.size());
		if (totalReviews > 0) {
			out.put("overallAverageStars", Math.round((sumWeighted / totalReviews) * 100) / 100.0);
		}
		// Highest average; tie-breaker: more reviews wins
		normalized.sort((a, b) -> {
			int cmp = Double.compare((Double) b.get("averageStars"), (Double) a.get("averageStars"));
			if (cmp != 0) return cmp;
			return Long.compare((Long) b.get("reviewCount"), (Long) a.get("reviewCount"));
		});
		out.put("highestRated", normalized.get(0));
		// Lowest average; tie-breaker: more reviews wins (more reliable low score)
		normalized.sort((a, b) -> {
			int cmp = Double.compare((Double) a.get("averageStars"), (Double) b.get("averageStars"));
			if (cmp != 0) return cmp;
			return Long.compare((Long) b.get("reviewCount"), (Long) a.get("reviewCount"));
		});
		out.put("lowestRated", normalized.get(0));
		// Most individual reviews
		Object[] mostRow = rows.stream()
				.max(Comparator.comparingLong(r -> ((Number) r[3]).longValue()))
				.orElse(null);
		if (mostRow != null) {
			Map<String, Object> mr = new LinkedHashMap<>();
			mr.put("filmId", ((Number) mostRow[0]).intValue());
			mr.put("movieName", (String) mostRow[1]);
			mr.put("averageStars", Math.round(((Number) mostRow[2]).doubleValue() * 100) / 100.0);
			mr.put("reviewCount", ((Number) mostRow[3]).longValue());
			out.put("mostReviewedFilm", mr);
		}
		return out;
	}
}
