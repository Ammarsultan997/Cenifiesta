package com.simplilearn.capstone2.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RestController;

import com.simplilearn.capstone2.service.RoleService;

/**
 * Role controller. Create New Role is not offered in this version;
 * only predefined roles (e.g. Admin, User) are used.
 */
@RestController
public class RoleController {
	@Autowired
	private RoleService roleservice;
}
