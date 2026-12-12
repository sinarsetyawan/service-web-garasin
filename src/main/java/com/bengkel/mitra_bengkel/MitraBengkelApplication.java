package com.bengkel.mitra_bengkel;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableAsync
public class MitraBengkelApplication {

	public static void main(String[] args) {
		SpringApplication.run(MitraBengkelApplication.class, args);
	}

}
