package com.hiba.tamouili;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class TamouiliV1Application {

	public static void main(String[] args) {
		SpringApplication.run(TamouiliV1Application.class, args);
	}

}
