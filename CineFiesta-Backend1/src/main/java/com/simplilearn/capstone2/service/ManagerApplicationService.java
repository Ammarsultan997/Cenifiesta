package com.simplilearn.capstone2.service;

import com.simplilearn.capstone2.dao.ManagerApplicationDao;
import com.simplilearn.capstone2.dao.UserDao;
import com.simplilearn.capstone2.entity.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class ManagerApplicationService {

	@Autowired
	private ManagerApplicationDao managerApplicationDao;

	@Autowired
	private UserDao userDao;

	@Autowired
	private UserService userService;

	private boolean hasOnlyUserRole(User user) {
		if (user.getRole() == null || user.getRole().isEmpty()) {
			return false;
		}
		return user.getRole().size() == 1
				&& user.getRole().stream().anyMatch(r -> "User".equals(r.getRoleName()));
	}

	@Transactional
	public ManagerApplication submit(String applicantUserName, ManagerApplicationSubmitRequest body) {
		if (body.getEmail() == null || body.getEmail().isBlank()) {
			throw new IllegalArgumentException("Email is required");
		}
		if (body.getMotivation() == null || body.getMotivation().isBlank()) {
			throw new IllegalArgumentException("Please describe why you want to become a manager");
		}
		User user = userDao.findById(applicantUserName)
				.orElseThrow(() -> new IllegalArgumentException("User not found"));
		if (!hasOnlyUserRole(user)) {
			throw new IllegalStateException("Only regular user accounts can apply to become a manager");
		}
		managerApplicationDao.findByApplicantUserNameAndStatus(applicantUserName, ManagerApplicationStatus.PENDING)
				.ifPresent(a -> {
					throw new IllegalStateException("You already have a pending application");
				});

		ManagerApplication app = new ManagerApplication();
		app.setApplicantUserName(applicantUserName);
		app.setDisplayFullName(user.getFullName());
		app.setEmail(body.getEmail().trim());
		app.setPhone(body.getPhone() != null ? body.getPhone().trim() : null);
		app.setMotivation(body.getMotivation().trim());
		app.setStatus(ManagerApplicationStatus.PENDING);
		app.setCreatedAt(LocalDateTime.now());
		return managerApplicationDao.save(app);
	}

	public Optional<ManagerApplication> findPendingForUser(String applicantUserName) {
		return managerApplicationDao.findByApplicantUserNameAndStatus(applicantUserName,
				ManagerApplicationStatus.PENDING);
	}

	public List<ManagerApplication> findAllForAdmin() {
		return managerApplicationDao.findAllByOrderByCreatedAtDesc();
	}

	@Transactional
	public ManagerApplication approve(long id, String reviewerUserName, ManagerApplicationApproveRequest body) {
		if (body.getLevel() == null) {
			throw new IllegalArgumentException("level is required (FULL or LIMITED)");
		}
		ManagerApplication app = managerApplicationDao.findById(id)
				.orElseThrow(() -> new IllegalArgumentException("Application not found"));
		if (app.getStatus() != ManagerApplicationStatus.PENDING) {
			throw new IllegalStateException("Application is not pending");
		}
		String roleToAssign = body.getLevel() == ManagerApprovalLevel.FULL ? "ManagerFull" : "ManagerLimited";
		userService.setUserRole(app.getApplicantUserName(), roleToAssign);
		app.setStatus(ManagerApplicationStatus.APPROVED);
		app.setReviewedAt(LocalDateTime.now());
		app.setReviewedByUserName(reviewerUserName);
		app.setApprovedLevel(body.getLevel());
		return managerApplicationDao.save(app);
	}

	@Transactional
	public ManagerApplication reject(long id, String reviewerUserName) {
		ManagerApplication app = managerApplicationDao.findById(id)
				.orElseThrow(() -> new IllegalArgumentException("Application not found"));
		if (app.getStatus() != ManagerApplicationStatus.PENDING) {
			throw new IllegalStateException("Application is not pending");
		}
		app.setStatus(ManagerApplicationStatus.REJECTED);
		app.setReviewedAt(LocalDateTime.now());
		app.setReviewedByUserName(reviewerUserName);
		return managerApplicationDao.save(app);
	}
}
