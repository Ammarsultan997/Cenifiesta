package com.simplilearn.capstone2.dao;

import com.simplilearn.capstone2.entity.Salle;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SalleDao extends CrudRepository<Salle, Integer> {
}