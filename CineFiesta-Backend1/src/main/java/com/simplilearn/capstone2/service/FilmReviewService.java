package com.simplilearn.capstone2.service;

import com.simplilearn.capstone2.configuration.JwtRequestFilter;
import com.simplilearn.capstone2.dao.FilmDao;
import com.simplilearn.capstone2.dao.FilmReviewDao;
import com.simplilearn.capstone2.dao.UserDao;
import com.simplilearn.capstone2.entity.*;
import com.simplilearn.capstone2.exception.BadRequestException;
import com.simplilearn.capstone2.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class FilmReviewService {

	@Autowired
	private FilmReviewDao filmReviewDao;
	@Autowired
	private FilmDao filmDao;
	@Autowired
	private UserDao userDao;

	@org.springframework.transaction.annotation.Transactional(readOnly = true)
	public FilmReviewsResponse getReviewsForFilm(int filmId) {
		filmDao.findById(filmId).orElseThrow(() -> new ResourceNotFoundException("Film not found."));
		List<FilmReview> list = filmReviewDao.findByFilm_FilmIdOrderByCreatedAtDesc(filmId);
		List<FilmReviewDto> dtos = list.stream().map(this::toDto).collect(Collectors.toList());
		double avg = 0;
		if (!list.isEmpty()) {
			avg = list.stream().mapToInt(FilmReview::getStars).average().orElse(0);
		}
		return new FilmReviewsResponse(avg, list.size(), dtos);
	}

	@Transactional
	public FilmReviewDto addOrUpdateReview(int filmId, FilmReviewRequest request) {
		if (request.getStars() < 1 || request.getStars() > 5) {
			throw new BadRequestException("Star rating must be between 1 and 5.");
		}
		String comment = request.getComment() != null ? request.getComment().trim() : "";
		if (comment.isEmpty()) {
			throw new BadRequestException("Please write a short comment.");
		}
		if (comment.length() > 2000) {
			throw new BadRequestException("Comment must be at most 2000 characters.");
		}
		Film film = filmDao.findById(filmId).orElseThrow(() -> new ResourceNotFoundException("Film not found."));
		String userName = JwtRequestFilter.CURRENT_USER;
		User user = userDao.findById(userName).orElseThrow(() -> new ResourceNotFoundException("User not found."));
		LocalDateTime now = LocalDateTime.now();
		Optional<FilmReview> existing = filmReviewDao.findByFilm_FilmIdAndUser_UserName(filmId, userName);
		FilmReview entity;
		if (existing.isPresent()) {
			entity = existing.get();
			entity.setStars(request.getStars());
			entity.setComment(comment);
		} else {
			entity = new FilmReview(film, user, request.getStars(), comment, now);
		}
		entity = filmReviewDao.save(entity);
		return toDto(entity);
	}

	private FilmReviewDto toDto(FilmReview r) {
		return new FilmReviewDto(
				r.getReviewId(),
				r.getFilm().getFilmId(),
				r.getUser().getUserName(),
				r.getUser().getFullName(),
				r.getStars(),
				r.getComment(),
				r.getCreatedAt()
		);
	}
}
