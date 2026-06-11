package com.simplilearn.capstone2.dao;

import com.simplilearn.capstone2.entity.Branch;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BranchDao extends CrudRepository<Branch, Integer> {
}
