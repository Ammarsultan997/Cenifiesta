package com.simplilearn.capstone2.entity;

/**
 * Body for POST /manager-applications (logged-in User accounts only).
 */
public class ManagerApplicationSubmitRequest {

	private String email;
	private String phone;
	private String motivation;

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
}
