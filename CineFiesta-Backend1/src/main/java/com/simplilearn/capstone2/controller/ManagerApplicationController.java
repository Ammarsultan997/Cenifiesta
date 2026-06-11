package com.simplilearn.capstone2.controller;

import com.simplilearn.capstone2.entity.ManagerApplication;
import com.simplilearn.capstone2.entity.ManagerApplicationApproveRequest;
import com.simplilearn.capstone2.entity.ManagerApplicationSubmitRequest;
import com.simplilearn.capstone2.security.SecurityRoles;
import com.simplilearn.capstone2.service.ManagerApplicationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@CrossOrigin
public class ManagerApplicationController {

	@Autowired
	private ManagerApplicationService managerApplicationService;

	@PreAuthorize("hasRole('User')")
	@PostMapping("/manager-applications")
	public ResponseEntity<ManagerApplication> submit(Principal principal, @RequestBody ManagerApplicationSubmitRequest body) {
		ManagerApplication saved = managerApplicationService.submit(principal.getName(), body);
		return ResponseEntity.ok(saved);
	}

	@PreAuthorize("hasRole('User')")
	@GetMapping("/manager-applications/me")
	public Map<String, Object> myApplicationStatus(Principal principal) {
		Map<String, Object> out = new HashMap<>();
		managerApplicationService.findPendingForUser(principal.getName()).ifPresentOrElse(
				app -> {
					out.put("pending", true);
					out.put("application", app);
				},
				() -> out.put("pending", false));
		return out;
	}

	@PreAuthorize(SecurityRoles.IS_MAIN_ADMIN)
	@GetMapping("/admin/manager-applications")
	public List<ManagerApplication> listAllForMainAdmin() {
		return managerApplicationService.findAllForAdmin();
	}

	@PreAuthorize(SecurityRoles.IS_MAIN_ADMIN)
	@PutMapping("/admin/manager-applications/{id}/approve")
	public ManagerApplication approve(@PathVariable long id, Authentication authentication,
			@RequestBody ManagerApplicationApproveRequest body) {
		return managerApplicationService.approve(id, authentication.getName(), body);
	}

	@PreAuthorize(SecurityRoles.IS_MAIN_ADMIN)
	@PutMapping("/admin/manager-applications/{id}/reject")
	public ManagerApplication reject(@PathVariable long id, Authentication authentication) {
		return managerApplicationService.reject(id, authentication.getName());
	}
}
