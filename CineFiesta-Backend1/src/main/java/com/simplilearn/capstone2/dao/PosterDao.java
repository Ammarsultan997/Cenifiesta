package com.simplilearn.capstone2.dao;

import com.simplilearn.capstone2.entity.Posters;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PosterDao extends CrudRepository<Posters, Long> {
}
