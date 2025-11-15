package com.example.tracker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class BrandMentionTrackerApplication {

	public static void main(String[] args) {
		SpringApplication.run(BrandMentionTrackerApplication.class, args);
	}

}
