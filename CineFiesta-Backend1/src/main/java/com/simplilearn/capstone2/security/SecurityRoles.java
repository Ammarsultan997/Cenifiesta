package com.simplilearn.capstone2.security;

/**
 * SpEL fragments for {@link org.springframework.security.access.prepost.PreAuthorize}.
 */
public final class SecurityRoles {

	private SecurityRoles() {}

	/** Main admin, full manager, or limited manager (operational back office). */
	public static final String IS_STAFF = "hasAnyRole('Admin','ManagerFull','ManagerLimited')";

	/** Regular customer or any staff (booking, cart, reviews, etc.). */
	public static final String IS_CUSTOMER_OR_STAFF = "hasAnyRole('User','Admin','ManagerFull','ManagerLimited')";

	/** Main admin or full manager (user management; full manager cannot assign Admin). */
	public static final String IS_MAIN_OR_FULL_MANAGER = "hasAnyRole('Admin','ManagerFull')";

	/** Site main administrator only (manager applications, promote to Admin). */
	public static final String IS_MAIN_ADMIN = "hasRole('Admin')";
}
