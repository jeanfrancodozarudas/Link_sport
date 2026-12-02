package com.linksport.linksport_backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class LinksportBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(LinksportBackendApplication.class, args);
	}

}
