package com.simplilearn.capstone2.controller;

import com.simplilearn.capstone2.entity.*;
import com.simplilearn.capstone2.exception.BadRequestException;
import com.simplilearn.capstone2.security.SecurityRoles;
import com.simplilearn.capstone2.service.FilmReviewService;
import com.simplilearn.capstone2.service.FilmService;
import com.simplilearn.capstone2.service.OmdbLiveRatingsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@RestController
@CrossOrigin
@RequestMapping("/films")
public class FilmController {

	@Autowired
	private FilmService filmService;
	@Autowired
	private FilmReviewService filmReviewService;
	@Autowired
	private OmdbLiveRatingsService omdbLiveRatingsService;

	@GetMapping
	public List<Film> getAllFilms() {
		return filmService.getAllFilms();
	}

	@GetMapping("/{id}")
	public ResponseEntity<Film> getFilmById(@PathVariable int id) {
		return filmService.getFilmById(id)
				.map(ResponseEntity::ok)
				.orElse(ResponseEntity.notFound().build());
	}

	@GetMapping("/{id}/reviews")
	public ResponseEntity<FilmReviewsResponse> getFilmReviews(@PathVariable("id") int filmId) {
		return ResponseEntity.ok(filmReviewService.getReviewsForFilm(filmId));
	}

	@GetMapping("/{id}/live-ratings")
	public ResponseEntity<LiveRatingsDto> getLiveRatings(@PathVariable int id) {
		return filmService.getFilmById(id)
				.map(f -> ResponseEntity.ok(omdbLiveRatingsService.fetchByTitle(f.getMovieName())))
				.orElse(ResponseEntity.notFound().build());
	}

	@PreAuthorize(SecurityRoles.IS_CUSTOMER_OR_STAFF)
	@PostMapping("/{id}/reviews")
	public ResponseEntity<FilmReviewDto> addFilmReview(@PathVariable("id") int filmId, @RequestBody FilmReviewRequest body) {
		return ResponseEntity.ok(filmReviewService.addOrUpdateReview(filmId, body));
	}

	@PreAuthorize(SecurityRoles.IS_STAFF)
	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<Film> createFilm(
			@RequestPart("film") Film film,
			@RequestPart(value = "posters", required = false) MultipartFile[] files) throws IOException {
		if (!hasNonEmptyPosterUpload(files)) {
			throw new BadRequestException("At least one official poster image is required to add a film.");
		}
		Set<Posters> posters = uploadPoster(files);
		Film saved = filmService.saveFilmWithPosters(film, posters);
		return ResponseEntity.status(HttpStatus.CREATED).body(saved);
	}

	@PreAuthorize(SecurityRoles.IS_STAFF)
	@PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<Film> updateFilm(
			@PathVariable int id,
			@RequestPart("film") Film film,
			@RequestPart(value = "posters", required = false) MultipartFile[] files) {
		java.util.Optional<Film> opt = filmService.getFilmById(id);
		if (!opt.isPresent()) {
			return new ResponseEntity<Film>(HttpStatus.NOT_FOUND);
		}
		Film existing = opt.get();
		existing.setMovieName(film.getMovieName());
		existing.setGenre(film.getGenre());
		existing.setDirector(film.getDirector());
		existing.setActors(film.getActors());
		existing.setLanguage(film.getLanguage());
		existing.setDescription(film.getDescription());
		existing.setDuration(film.getDuration());
		existing.setImdbRating(film.getImdbRating());
		existing.setRottenTomatoesCritics(film.getRottenTomatoesCritics());
		existing.setRottenTomatoesAudience(film.getRottenTomatoesAudience());
		existing.setMetacriticScore(film.getMetacriticScore());
		try {
			boolean hasNewUpload = hasNonEmptyPosterUpload(files);
			boolean hadPosters = existing.getMoviePoster() != null && !existing.getMoviePoster().isEmpty();
			if (!hasNewUpload && !hadPosters) {
				throw new BadRequestException("At least one official poster image is required. Upload a poster for this film.");
			}
			if (hasNewUpload) {
				Set<Posters> posters = uploadPoster(files);
				existing.setMoviePoster(posters);
			}
			Film saved = filmService.saveFilm(existing);
			return ResponseEntity.ok(saved);
		} catch (BadRequestException e) {
			throw e;
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
		}
	}

	@PreAuthorize(SecurityRoles.IS_STAFF)
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> deleteFilm(@PathVariable int id) {
		if (!filmService.getFilmById(id).isPresent()) {
			return ResponseEntity.notFound().build();
		}
		filmService.deleteFilm(id);
		return ResponseEntity.noContent().build();
	}

	private static boolean hasNonEmptyPosterUpload(MultipartFile[] files) {
		if (files == null || files.length == 0) {
			return false;
		}
		for (MultipartFile f : files) {
			if (f != null && !f.isEmpty()) {
				return true;
			}
		}
		return false;
	}

	private Set<Posters> uploadPoster(MultipartFile[] multipartFiles) throws IOException {
		Set<Posters> posters = new HashSet<>();
		for (MultipartFile file : multipartFiles) {
			if (file == null || file.isEmpty()) {
				continue;
			}
			Posters p = new Posters(file.getOriginalFilename(), file.getContentType(), file.getBytes());
			posters.add(p);
		}
		if (posters.isEmpty()) {
			throw new BadRequestException("At least one official poster image is required to add a film.");
		}
		return posters;
	}
}
