package com.simplilearn.capstone2.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.simplilearn.capstone2.entity.LiveRatingsDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class OmdbLiveRatingsService {

	private static final Logger log = LoggerFactory.getLogger(OmdbLiveRatingsService.class);
	private static final Pattern MC_SCORE = Pattern.compile("(\\d+)");

	private final RestTemplate restTemplate = new RestTemplate();
	private final ObjectMapper objectMapper = new ObjectMapper();

	@Value("${app.omdb.api-key:}")
	private String apiKey;

	public LiveRatingsDto fetchByTitle(String movieTitle) {
		if (movieTitle == null || movieTitle.isBlank()) {
			return LiveRatingsDto.disabled("No film title.");
		}
		if (apiKey == null || apiKey.isBlank()) {
			return LiveRatingsDto.disabled("Set app.omdb.api-key in application-local.properties to enable live ratings (free key at omdbapi.com).");
		}
		try {
			// build(false): let Spring encode spaces and special chars (build(true) rejects raw spaces in "t").
			URI uri = UriComponentsBuilder.fromHttpUrl("http://www.omdbapi.com/")
					.queryParam("t", movieTitle.trim())
					.queryParam("apikey", apiKey.trim())
					.encode()
					.build()
					.toUri();
			String body = restTemplate.getForObject(uri, String.class);
			if (body == null || body.isEmpty()) {
				return LiveRatingsDto.disabled("Empty response from OMDb.");
			}
			JsonNode root = objectMapper.readTree(body);
			if (root.path("Response").asText().equalsIgnoreCase("False")) {
				String err = root.path("Error").asText("Film not found on OMDb.");
				return LiveRatingsDto.disabled(err);
			}
			Double imdb = parseImdb(root.path("imdbRating").asText(null));
			String rtCritics = null;
			String rtAudience = null;
			Integer mc = null;
			JsonNode ratings = root.path("Ratings");
			if (ratings.isArray()) {
				for (JsonNode r : ratings) {
					String src = r.path("Source").asText("");
					String val = r.path("Value").asText("");
					if (src.contains("Rotten Tomatoes")) {
						rtCritics = val;
					} else if (src.contains("Metacritic")) {
						mc = parseMetacritic(val);
					}
				}
			}
			return LiveRatingsDto.ok("OMDb", imdb, rtCritics, rtAudience, mc);
		} catch (Exception e) {
			log.warn("OMDb request failed: {}", e.getMessage());
			return LiveRatingsDto.disabled("Could not reach OMDb: " + e.getMessage());
		}
	}

	private static Double parseImdb(String s) {
		if (s == null || s.isBlank() || "N/A".equalsIgnoreCase(s)) {
			return null;
		}
		try {
			return Double.parseDouble(s.replace(",", "."));
		} catch (NumberFormatException e) {
			return null;
		}
	}

	private static Integer parseMetacritic(String val) {
		if (val == null || val.isBlank()) {
			return null;
		}
		Matcher m = MC_SCORE.matcher(val);
		if (m.find()) {
			return Integer.parseInt(m.group(1));
		}
		return null;
	}
}
