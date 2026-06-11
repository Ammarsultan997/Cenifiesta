package com.simplilearn.capstone2.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.simplilearn.capstone2.entity.User;
import com.simplilearn.capstone2.security.SecurityRoles;
import com.simplilearn.capstone2.service.UserService;

import java.util.Map;

@RestController
public class UserController {
	@Autowired
	private UserService userservice;

	@PostMapping({"/registerNewUser"})
	public User RegisterNewUser(@RequestBody User user) {
		return userservice.RegisterNewUser(user); 
	}
	
	@GetMapping({"/forAdmin"})
	@PreAuthorize(SecurityRoles.IS_MAIN_ADMIN)
	public String forAdmin() {
		return "This URL is only accessible to main admin";
	}
	
	@GetMapping({"/forUser"})
	@PreAuthorize("hasRole('User')")
	public String forUser() {
		return "This URL is only accessible to User";
	}

	@GetMapping({"/admin/users"})
	@PreAuthorize(SecurityRoles.IS_MAIN_OR_FULL_MANAGER)
	public java.util.List<User> getAllUsers() {
		return userservice.findAllUsers();
	}

	@PutMapping({"/admin/users/{userName}/enabled"})
	@PreAuthorize(SecurityRoles.IS_MAIN_OR_FULL_MANAGER)
	public User setUserEnabled(@PathVariable String userName, @RequestBody Map<String, Boolean> body) {
		Boolean enabled = body.get("enabled");
		if (enabled == null) {
			throw new IllegalArgumentException("enabled is required");
		}
		return userservice.setUserEnabled(userName, enabled);
	}

	@PutMapping({"/admin/users/{userName}/role"})
	@PreAuthorize(SecurityRoles.IS_MAIN_OR_FULL_MANAGER)
	public User setUserRole(@PathVariable String userName, @RequestBody Map<String, String> body) {
		String roleName = body.get("roleName");
		if (roleName == null || roleName.isEmpty()) {
			throw new IllegalArgumentException("roleName is required");
		}
		Authentication auth = SecurityContextHolder.getContext().getAuthentication();
		boolean isMainAdmin = auth.getAuthorities().stream()
				.anyMatch(a -> "ROLE_Admin".equals(a.getAuthority()));
		return userservice.setUserRoleFromStaff(isMainAdmin, userName, roleName);
	}
}
