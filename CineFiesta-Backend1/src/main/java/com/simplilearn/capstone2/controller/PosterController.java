package com.simplilearn.capstone2.controller;

import com.simplilearn.capstone2.dao.PosterDao;
import com.simplilearn.capstone2.entity.Posters;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@CrossOrigin
@RequestMapping("/posters")
public class PosterController {

	@Autowired
	private PosterDao posterDao;

	@GetMapping("/{posterId}/image")
	public ResponseEntity<byte[]> getPosterImage(@PathVariable long posterId) {
		Optional<Posters> opt = posterDao.findById(posterId);
		if (!opt.isPresent()) {
			return ResponseEntity.notFound().build();
		}
		Posters poster = opt.get();
		byte[] pic = poster.getPic();
		if (pic == null || pic.length == 0) {
			return ResponseEntity.notFound().build();
		}
		String contentType = poster.getType() != null ? poster.getType() : "image/jpeg";
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.parseMediaType(contentType));
		headers.setCacheControl("public, max-age=86400");
		return new ResponseEntity<>(pic, headers, HttpStatus.OK);
	}
}
