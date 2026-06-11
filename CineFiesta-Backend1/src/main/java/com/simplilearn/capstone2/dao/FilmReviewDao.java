package com.simplilearn.capstone2.dao;

import com.simplilearn.capstone2.entity.FilmReview;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FilmReviewDao extends CrudRepository<FilmReview, Integer> {

	/**
	 * Per-film averages from subscriber star ratings (1–5).
	 */
	@Query("SELECT f.filmId, f.movieName, AVG(r.stars), COUNT(r) FROM FilmReview r JOIN r.film f GROUP BY f.filmId, f.movieName")
	List<Object[]> aggregateSubscriberRatingsByFilm();

	List<FilmReview> findByFilm_FilmIdOrderByCreatedAtDesc(int filmId);

	Optional<FilmReview> findByFilm_FilmIdAndUser_UserName(int filmId, String userName);
}
