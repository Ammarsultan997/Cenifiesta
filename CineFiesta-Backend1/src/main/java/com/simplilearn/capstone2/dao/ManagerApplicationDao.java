package com.simplilearn.capstone2.dao;

import com.simplilearn.capstone2.entity.ManagerApplication;
import com.simplilearn.capstone2.entity.ManagerApplicationStatus;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ManagerApplicationDao extends CrudRepository<ManagerApplication, Long> {

	Optional<ManagerApplication> findByApplicantUserNameAndStatus(String applicantUserName,
			ManagerApplicationStatus status);

	List<ManagerApplication> findAllByOrderByCreatedAtDesc();

	List<ManagerApplication> findByStatusOrderByCreatedAtDesc(ManagerApplicationStatus status);
}
