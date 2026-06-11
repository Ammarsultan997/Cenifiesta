package com.simplilearn.capstone2;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CineFiestaBackend1Application {

	public static void main(String[] args) {
		SpringApplication.run(CineFiestaBackend1Application.class, args);
	}

}
