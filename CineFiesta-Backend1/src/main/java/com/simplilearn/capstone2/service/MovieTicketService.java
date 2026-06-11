package com.simplilearn.capstone2.service;

import com.simplilearn.capstone2.configuration.JwtRequestFilter;
import com.simplilearn.capstone2.dao.CartDao;
import com.simplilearn.capstone2.dao.MovieTicketDao;
import com.simplilearn.capstone2.dao.OrderDetailDao;
import com.simplilearn.capstone2.dao.UserDao;
import com.simplilearn.capstone2.dao.FilmDao;
import com.simplilearn.capstone2.exception.BadRequestException;
import com.simplilearn.capstone2.entity.AddTicketRequestDto;
import com.simplilearn.capstone2.entity.BulkShowtimeRequest;
import com.simplilearn.capstone2.entity.Cart;
import com.simplilearn.capstone2.entity.Film;
import com.simplilearn.capstone2.entity.MovieTickets;
import com.simplilearn.capstone2.entity.Posters;
import com.simplilearn.capstone2.entity.Salle;
import com.simplilearn.capstone2.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class MovieTicketService {

	@Autowired
	private MovieTicketDao mtDao;

	@Autowired
	private UserDao userDao;

	@Autowired
	private CartDao cartDao;

	@Autowired
	private SalleService salleService;

	@Autowired
	private FilmDao filmDao;

	@Autowired
	private OrderDetailDao orderDetailDao;

	public MovieTickets addNewTicket(MovieTickets mt) {
		return mtDao.save(mt);
	}

	@org.springframework.transaction.annotation.Transactional
	public MovieTickets addNewTicketWithFilm(AddTicketRequestDto dto, Set<Posters> posters) {
		if (posters == null || posters.isEmpty()) {
			throw new BadRequestException("At least one official poster image is required when creating a film.");
		}
		Film film = new Film();
		film.setMovieName(dto.getMovieName());
		film.setGenre(dto.getGenre());
		film.setDirector(dto.getDirector());
		film.setActors(dto.getActors());
		film.setLanguage(dto.getLanguage());
		film.setDescription(dto.getDescription());
		film.setDuration(dto.getDuration());
		film.setMoviePoster(posters);
		film = filmDao.save(film);
		Salle salle = salleService.getSalleById(dto.getSalleId());
		String s = dto.getShowTime() != null ? dto.getShowTime().trim() : "";
		if (s.length() == 16) s = s + ":00";
		LocalDateTime showTime = LocalDateTime.parse(s, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
		MovieTickets mt = new MovieTickets();
		mt.setFilm(film);
		mt.setSalle(salle);
		mt.setShowTime(showTime);
		mt.setActualPrice(dto.getActualPrice());
		mt.setDiscountedPrice(dto.getDiscountedPrice());
		return mtDao.save(mt);
	}

	public List<MovieTickets> getAllTickets() {
		return (List<MovieTickets>) mtDao.findAll();
	}

	public void deleteTicket(Integer ticketId) {
		if (orderDetailDao.existsByMovieTicket_TicketId(ticketId)) {
			throw new BadRequestException("Cannot delete showtime that has orders.");
		}
		mtDao.deleteById(ticketId);
	}

	public MovieTickets getTicketsById(Integer ticketId) {
		return mtDao.findById(ticketId).get();
	}

	public List<MovieTickets> getTicketDetails(boolean isSingleTicketCheckout, Integer ticketId) {
		if (isSingleTicketCheckout && ticketId != 0) {
			List<MovieTickets> list = new ArrayList<>();
			MovieTickets ticket = mtDao.findById(ticketId).get();
			list.add(ticket);
			return list;
		} else {
			String username = JwtRequestFilter.CURRENT_USER;
			User user = userDao.findById(username).get();
			List<Cart> cart = cartDao.findByUser(user);
			return cart.stream().map(Cart::getMovieTicket).collect(Collectors.toList());
		}
	}

	public List<MovieTickets> getShowtimesByDateRange(LocalDateTime from, LocalDateTime to) {
		LocalDateTime now = LocalDateTime.now();
		return mtDao.findByShowTimeBetweenOrderByShowTimeAsc(from, to).stream()
				.filter(t -> t.getShowTime().isAfter(now))
				.collect(Collectors.toList());
	}

	public List<MovieTickets> getAllShowtimesOrdered() {
		LocalDateTime now = LocalDateTime.now();
		return mtDao.findAllByOrderByShowTimeAsc().stream()
				.filter(t -> t.getShowTime().isAfter(now))
				.collect(Collectors.toList());
	}

	@org.springframework.transaction.annotation.Transactional
	public List<MovieTickets> addBulkShowtimes(BulkShowtimeRequest request) {
		if (request.getShowTimes() == null || request.getShowTimes().isEmpty()) {
			throw new IllegalArgumentException("showTimes must not be empty");
		}
		Film film = filmDao.findById(request.getFilmId())
				.orElseThrow(() -> new IllegalArgumentException("Film not found: " + request.getFilmId()));
		Salle salle = salleService.getSalleById(request.getSalleId());
		List<MovieTickets> created = new ArrayList<>();
		for (String showTimeStr : request.getShowTimes()) {
			String s = showTimeStr.trim();
			if (s.length() == 16) s = s + ":00";
			LocalDateTime showTime = LocalDateTime.parse(s, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
			MovieTickets mt = new MovieTickets();
			mt.setFilm(film);
			mt.setActualPrice(request.getActualPrice());
			mt.setDiscountedPrice(request.getDiscountedPrice());
			mt.setShowTime(showTime);
			mt.setSalle(salle);
			created.add(mtDao.save(mt));
		}
		return created;
	}
}