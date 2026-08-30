package io.github.ibrahimbayramli.seldon.testapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SeldonTestApplication {

	public static void main(String[] args) {
		SpringApplication.run(SeldonTestApplication.class, args);
	}

}
