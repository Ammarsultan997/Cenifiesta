package com.simplilearn.capstone2.service;

import com.simplilearn.capstone2.dao.FilmDao;
import com.simplilearn.capstone2.entity.Film;
import com.simplilearn.capstone2.entity.Posters;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Service
public class FilmService {

	@Autowired
	private FilmDao filmDao;

	public List<Film> getAllFilms() {
		return StreamSupport.stream(filmDao.findAll().spliterator(), false).collect(Collectors.toList());
	}

	public Optional<Film> getFilmById(int filmId) {
		return filmDao.findById(filmId);
	}

	public Film saveFilm(Film film) {
		return filmDao.save(film);
	}

	public Film saveFilmWithPosters(Film film, Set<Posters> posters) {
		if (posters != null && !posters.isEmpty()) {
			film.setMoviePoster(posters);
		}
		return filmDao.save(film);
	}

	public void deleteFilm(int filmId) {
		filmDao.deleteById(filmId);
	}

	public long count() {
		return filmDao.count();
	}
}
