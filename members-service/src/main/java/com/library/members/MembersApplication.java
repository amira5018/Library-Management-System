package com.library.members;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** scanBasePackages = "com.library" so Spring finds the shared classes too. */
@SpringBootApplication(scanBasePackages = "com.library")
public class MembersApplication {

    public static void main(String[] args) {
        SpringApplication.run(MembersApplication.class, args);
    }
}
