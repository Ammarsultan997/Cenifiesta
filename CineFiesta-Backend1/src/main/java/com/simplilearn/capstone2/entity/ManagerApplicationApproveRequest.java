package com.simplilearn.capstone2.entity;

/**
 * Body for approving a manager request (main admin only).
 */
public class ManagerApplicationApproveRequest {

	/** FULL → {@code ManagerFull}, LIMITED → {@code ManagerLimited}. */
	private ManagerApprovalLevel level;

	public ManagerApprovalLevel getLevel() {
		return level;
	}

	public void setLevel(ManagerApprovalLevel level) {
		this.level = level;
	}
}
