package com.simplilearn.capstone2.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.simplilearn.capstone2.entity.JwtRequest;
import com.simplilearn.capstone2.entity.JwtResponse;
import com.simplilearn.capstone2.service.JwtService;

import java.util.HashMap;
import java.util.Map;

@RestController
@CrossOrigin
public class JwtController {
	@Autowired
	private JwtService jwtservice;

	@PostMapping({"/authenticate"})
	public ResponseEntity<?> CreateJwtToken(@RequestBody JwtRequest jwtrequest) {
		try {
			JwtResponse response = jwtservice.createJwtToken(jwtrequest);
			return ResponseEntity.ok(response);
		} catch (Exception e) {
			Map<String, String> error = new HashMap<>();
			error.put("message", e.getMessage() != null ? e.getMessage() : "Authentication failed");
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
		}
	}
}
