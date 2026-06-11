package com.simplilearn.capstone2.entity;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "manager_applications")
public class ManagerApplication {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String applicantUserName;

	private String displayFullName;

	@Column(nullable = false, length = 320)
	private String email;

	@Column(length = 64)
	private String phone;

	@Column(length = 4000)
	private String motivation;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ManagerApplicationStatus status = ManagerApplicationStatus.PENDING;

	@Column(nullable = false)
	private LocalDateTime createdAt;

	private LocalDateTime reviewedAt;

	private String reviewedByUserName;

	@Enumerated(EnumType.STRING)
	@Column(length = 20)
	private ManagerApprovalLevel approvedLevel;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getApplicantUserName() {
		return applicantUserName;
	}

	public void setApplicantUserName(String applicantUserName) {
		this.applicantUserName = applicantUserName;
	}

	public String getDisplayFullName() {
		return displayFullName;
	}

	public void setDisplayFullName(String displayFullName) {
		this.displayFullName = displayFullName;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}

	public String getMotivation() {
		return motivation;
	}

	public void setMotivation(String motivation) {
		this.motivation = motivation;
	}

	public ManagerApplicationStatus getStatus() {
		return status;
	}

	public void setStatus(ManagerApplicationStatus status) {
		this.status = status;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public LocalDateTime getReviewedAt() {
		return reviewedAt;
	}

	public void setReviewedAt(LocalDateTime reviewedAt) {
		this.reviewedAt = reviewedAt;
	}

	public String getReviewedByUserName() {
		return reviewedByUserName;
	}

	public void setReviewedByUserName(String reviewedByUserName) {
		this.reviewedByUserName = reviewedByUserName;
	}

	public ManagerApprovalLevel getApprovedLevel() {
		return approvedLevel;
	}

	public void setApprovedLevel(ManagerApprovalLevel approvedLevel) {
		this.approvedLevel = approvedLevel;
	}
}
