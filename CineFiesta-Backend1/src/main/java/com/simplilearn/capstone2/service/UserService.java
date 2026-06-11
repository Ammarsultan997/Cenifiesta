package com.simplilearn.capstone2.service;

import com.simplilearn.capstone2.dao.RoleDao;
import com.simplilearn.capstone2.dao.UserDao;
import com.simplilearn.capstone2.entity.Role;
import com.simplilearn.capstone2.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class UserService {

	@Autowired
	private UserDao userDao;

	@Autowired
	private RoleDao roleDao;

	@Autowired
	private PasswordEncoder passwordEncoder;

	public User RegisterNewUser(User user) {
		Role role = roleDao.findById("User").get();
		Set<Role> roles = new HashSet<>();
		roles.add(role);
		user.setRole(roles);
		user.setUserpassword(getEncodedPassword(user.getUserpassword()));
		return userDao.save(user);
	}

	@PostConstruct
	public void initRolesAndUser() {
		// Initialize roles
		Role adminRole = new Role();
		adminRole.setRoleName("Admin");
		adminRole.setRoleDescription("Administrative role for the website");
		if (roleDao.findById("Admin").isEmpty()) {
			roleDao.save(adminRole);
		}

		Role userRole = new Role();
		userRole.setRoleName("User");
		userRole.setRoleDescription("Default role for newly created user");
		if (roleDao.findById("User").isEmpty()) {
			roleDao.save(userRole);
		}

		Role managerFull = new Role();
		managerFull.setRoleName("ManagerFull");
		managerFull.setRoleDescription("Manager with full permissions (except main admin actions)");
		if (roleDao.findById("ManagerFull").isEmpty()) {
			roleDao.save(managerFull);
		}

		Role managerLimited = new Role();
		managerLimited.setRoleName("ManagerLimited");
		managerLimited.setRoleDescription("Manager with limited permissions (cannot add managers)");
		if (roleDao.findById("ManagerLimited").isEmpty()) {
			roleDao.save(managerLimited);
		}

		// Initialize admin user
		User adminUser = new User();
		adminUser.setFullName("admin");
		adminUser.setUserName("admin123");
		adminUser.setUserpassword(getEncodedPassword("9977"));
		adminUser.setEnabled(true);
		Set<Role> adminRoles = new HashSet<>();
		adminRoles.add(adminRole);
		adminUser.setRole(adminRoles);
		if (userDao.findById("admin123").isEmpty()) {
			userDao.save(adminUser);
		} else {
			// Ensure existing admin is enabled (e.g. after enabled column was added with default 0)
			User existing = userDao.findById("admin123").get();
			if (!existing.isEnabled()) {
				existing.setEnabled(true);
				userDao.save(existing);
			}
		}
		// Branches, salles, seats, films and showtimes are seeded by DatabaseSeeder when DB is empty.
	}

	public String getEncodedPassword(String password) {
		return passwordEncoder.encode(password);
	}

	public List<User> findAllUsers() {
		return (List<User>) userDao.findAll();
	}

	public User setUserEnabled(String userName, boolean enabled) {
		User user = userDao.findById(userName)
				.orElseThrow(() -> new IllegalArgumentException("User not found: " + userName));
		user.setEnabled(enabled);
		return userDao.save(user);
	}

	private static final List<String> ASSIGNABLE_ROLES = Arrays.asList(
			"Admin", "User", "ManagerFull", "ManagerLimited");

	/**
	 * Assign a role by name (internal / trusted callers). Validates role exists.
	 */
	public User setUserRole(String userName, String roleName) {
		if (!ASSIGNABLE_ROLES.contains(roleName)) {
			throw new IllegalArgumentException("Invalid role: " + roleName);
		}
		User user = userDao.findById(userName)
				.orElseThrow(() -> new IllegalArgumentException("User not found: " + userName));
		Role role = roleDao.findById(roleName)
				.orElseThrow(() -> new IllegalArgumentException("Role not found: " + roleName));
		Set<Role> roles = new HashSet<>();
		roles.add(role);
		user.setRole(roles);
		return userDao.save(user);
	}

	/**
	 * Staff UI: main admin can assign any role; full manager can assign User / ManagerFull / ManagerLimited only.
	 */
	public User setUserRoleFromStaff(boolean callerIsMainAdmin, String targetUserName, String roleName) {
		if (!ASSIGNABLE_ROLES.contains(roleName)) {
			throw new IllegalArgumentException("Invalid role: " + roleName);
		}
		User target = userDao.findById(targetUserName)
				.orElseThrow(() -> new IllegalArgumentException("User not found: " + targetUserName));
		boolean targetIsAdmin = target.getRole() != null && target.getRole().stream()
				.anyMatch(r -> "Admin".equals(r.getRoleName()));
		if (targetIsAdmin && !callerIsMainAdmin) {
			throw new IllegalArgumentException("Only the main administrator can change roles for an Admin account");
		}
		if (!callerIsMainAdmin) {
			if ("Admin".equals(roleName)) {
				throw new IllegalArgumentException("Only the main administrator can assign the Admin role");
			}
			if (!Arrays.asList("User", "ManagerFull", "ManagerLimited").contains(roleName)) {
				throw new IllegalArgumentException("Invalid role for full manager");
			}
		}
		return setUserRole(targetUserName, roleName);
	}
}