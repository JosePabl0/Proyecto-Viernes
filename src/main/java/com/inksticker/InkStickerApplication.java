package com.inksticker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
// import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@SpringBootApplication
public class InkStickerApplication {

	public static void main(String[] args) {
		// System.out.println("HASH 1234: " + new BCryptPasswordEncoder().encode("1234"));
		SpringApplication.run(InkStickerApplication.class, args);
	}

}