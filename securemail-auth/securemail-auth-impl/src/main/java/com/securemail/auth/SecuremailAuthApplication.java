package com.securemail.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan(basePackages = {"com.securemail.auth", "com.securemail.common"})
public class SecuremailAuthApplication {

    public static void main(String[] args) {
        SpringApplication.run(SecuremailAuthApplication.class, args);
    }
}
