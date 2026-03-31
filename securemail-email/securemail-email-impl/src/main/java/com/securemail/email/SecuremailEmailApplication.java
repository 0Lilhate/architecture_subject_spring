package com.securemail.email;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@org.springframework.context.annotation.ComponentScan(basePackages = {"com.securemail.email", "com.securemail.common"})
@EnableScheduling
public class SecuremailEmailApplication {

    public static void main(String[] args) {
        SpringApplication.run(SecuremailEmailApplication.class, args);
    }
}
