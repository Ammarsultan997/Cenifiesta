package com.simplilearn.capstone2.controller;

import com.simplilearn.capstone2.entity.AddTicketRequestDto;
import com.simplilearn.capstone2.entity.BulkShowtimeRequest;
import com.simplilearn.capstone2.entity.MovieTickets;
import com.simplilearn.capstone2.entity.Posters;
import com.simplilearn.capstone2.exception.BadRequestException;
import com.simplilearn.capstone2.security.SecurityRoles;
import com.simplilearn.capstone2.service.MovieTicketService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@RestController
@CrossOrigin
public class MovieTicketController {

	@Autowired
	private MovieTicketService mtService;

	@PreAuthorize(SecurityRoles.IS_STAFF)
	@PostMapping(value = "/movieticket/add", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public MovieTickets addNewTicket(@RequestPart("movieticket") AddTicketRequestDto dto,
									 @RequestPart(value = "posters", required = false) MultipartFile[] file) throws IOException {
		if (!hasNonEmptyPosterUpload(file)) {
			throw new BadRequestException("At least one official poster image is required when adding a film with this form.");
		}
		Set<Posters> posters = uploadPoster(file);
		return mtService.addNewTicketWithFilm(dto, posters);
	}

	private static boolean hasNonEmptyPosterUpload(MultipartFile[] files) {
		if (files == null || files.length == 0) {
			return false;
		}
		for (MultipartFile f : files) {
			if (f != null && !f.isEmpty()) {
				return true;
			}
		}
		return false;
	}

	public Set<Posters> uploadPoster(MultipartFile[] multipartFiles) throws IOException {
		Set<Posters> posters = new HashSet<>();
		for (MultipartFile file : multipartFiles) {
			if (file == null || file.isEmpty()) {
				continue;
			}
			Posters p = new Posters(file.getOriginalFilename(), file.getContentType(), file.getBytes());
			posters.add(p);
		}
		if (posters.isEmpty()) {
			throw new BadRequestException("At least one official poster image is required when adding a film with this form.");
		}
		return posters;
	}

	@GetMapping("/movieticket/showall")
	public List<MovieTickets> getAllTickets() {
		return mtService.getAllTickets();
	}

	@PreAuthorize(SecurityRoles.IS_STAFF)
	@DeleteMapping("/deleteticket/{ticketId}")
	public void deleteTicket(@PathVariable("ticketId") Integer ticketId) {
		mtService.deleteTicket(ticketId);
	}

	@GetMapping("getTicketById/{ticketId}")
	public MovieTickets getTicketById(@PathVariable Integer ticketId) {
		return mtService.getTicketsById(ticketId);
	}

	@PreAuthorize(SecurityRoles.IS_CUSTOMER_OR_STAFF)
	@GetMapping("/getTicketDetails/{isSingleTicketCheckout}/{ticketId}")
	public List<MovieTickets> getTicketDetails(@PathVariable(name = "isSingleTicketCheckout") boolean isSingleTicketCheckout,
											   @PathVariable(name = "ticketId") Integer ticketId) {
		return mtService.getTicketDetails(isSingleTicketCheckout, ticketId);
	}

	@GetMapping("/showtimes")
	public List<MovieTickets> getShowtimes(@RequestParam(required = false) String from,
										  @RequestParam(required = false) String to) {
		if (from != null && !from.isEmpty() && to != null && !to.isEmpty()) {
			LocalDate fromDate = LocalDate.parse(from);
			LocalDate toDate = LocalDate.parse(to);
			LocalDateTime start = LocalDateTime.of(fromDate, LocalTime.MIN);
			LocalDateTime end = LocalDateTime.of(toDate, LocalTime.MAX);
			return mtService.getShowtimesByDateRange(start, end);
		}
		return mtService.getAllShowtimesOrdered();
	}

	@PreAuthorize(SecurityRoles.IS_STAFF)
	@PostMapping(value = "/admin/movieticket/bulk", consumes = MediaType.APPLICATION_JSON_VALUE)
	public List<MovieTickets> createBulkShowtimes(@RequestBody BulkShowtimeRequest request) {
		return mtService.addBulkShowtimes(request);
	}

}