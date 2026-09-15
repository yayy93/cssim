package com.cssim;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import com.cssim.config.SeedProperties;

@SpringBootApplication
@EnableConfigurationProperties(SeedProperties.class)
public class CssimApplication {

	public static void main(String[] args) {
		SpringApplication.run(CssimApplication.class, args);
	}

}
