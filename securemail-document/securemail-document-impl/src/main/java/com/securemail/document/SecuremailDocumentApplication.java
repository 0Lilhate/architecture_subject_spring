package com.securemail.document;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@org.springframework.context.annotation.ComponentScan(basePackages = {"com.securemail.document", "com.securemail.common"})
public class SecuremailDocumentApplication {

    public static void main(String[] args) {
        SpringApplication.run(SecuremailDocumentApplication.class, args);
    }
}
