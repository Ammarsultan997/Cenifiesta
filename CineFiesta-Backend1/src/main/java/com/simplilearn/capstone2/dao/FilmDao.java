package com.simplilearn.capstone2.dao;

import com.simplilearn.capstone2.entity.Film;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FilmDao extends CrudRepository<Film, Integer> {
}
