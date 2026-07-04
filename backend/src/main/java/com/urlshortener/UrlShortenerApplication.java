package com.urlshortener;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@Slf4j
@SpringBootApplication
@EnableConfigurationProperties
public class UrlShortenerApplication {

	public static void main(String[] args) {
		log.info("Starting URL Shortener Application...");
		SpringApplication.run(UrlShortenerApplication.class, args);
		log.info("URL Shortener Application started successfully!");
	}

}
