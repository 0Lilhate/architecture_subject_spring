package com.securemail.sync;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@org.springframework.context.annotation.ComponentScan(basePackages = {"com.securemail.sync", "com.securemail.common"})
@EnableScheduling
public class SecuremailSyncApplication {

    public static void main(String[] args) {
        SpringApplication.run(SecuremailSyncApplication.class, args);
    }
}
