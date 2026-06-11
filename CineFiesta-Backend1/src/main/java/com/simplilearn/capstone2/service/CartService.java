package com.simplilearn.capstone2.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.simplilearn.capstone2.configuration.JwtRequestFilter;
import com.simplilearn.capstone2.dao.CartDao;
import com.simplilearn.capstone2.dao.MovieTicketDao;
import com.simplilearn.capstone2.dao.UserDao;
import com.simplilearn.capstone2.entity.Cart;
import com.simplilearn.capstone2.entity.MovieTickets;
import com.simplilearn.capstone2.entity.User;
import com.simplilearn.capstone2.exception.BadRequestException;
import com.simplilearn.capstone2.exception.ResourceNotFoundException;
import com.simplilearn.capstone2.exception.UnauthorizedException;

@Service
public class CartService {
	@Autowired
	private CartDao cartDao;
	
	@Autowired
	private MovieTicketDao mtDao;
	
	@Autowired
	private UserDao userDao;
	
	public void deleteCartItem(Integer cartId){
		cartDao.deleteById(cartId);
	}
	
	public Cart addToCart(Integer ticketId) {
		MovieTickets movieTicket = mtDao.findById(ticketId)
				.orElseThrow(() -> new ResourceNotFoundException("Ticket not found: " + ticketId));
		String username = JwtRequestFilter.CURRENT_USER;
		if (username == null || username.isEmpty()) {
			throw new UnauthorizedException("User not authenticated");
		}
		User user = userDao.findById(username)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));
		Cart cart = new Cart(movieTicket, user);
		return cartDao.save(cart);
	}
	
	public List<Cart> getCartDetails() {
		String username = JwtRequestFilter.CURRENT_USER;
		if (username == null || username.isEmpty()) {
			throw new UnauthorizedException("User not authenticated");
		}
		User user = userDao.findById(username)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));
		LocalDateTime now = LocalDateTime.now();
		return cartDao.findByUser(user).stream()
				.filter(cart -> cart.getMovieTicket() != null && cart.getMovieTicket().getShowTime() != null
						&& !cart.getMovieTicket().getShowTime().isBefore(now))
				.collect(Collectors.toList());
	}

	public Cart getCartById(Integer cartId) {
		return cartDao.findById(cartId).orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));
	}

	public Cart proceedToCheckout(Integer cartId) {
		Cart cart = getCartById(cartId);
		if (cart.getMovieTicket() == null || cart.getMovieTicket().getShowTime() == null) {
			throw new BadRequestException("Invalid cart item.");
		}
		if (cart.getMovieTicket().getShowTime().isBefore(LocalDateTime.now())) {
			throw new BadRequestException("Showtime has passed; please remove this item from cart.");
		}
		return cart;
	}

}
