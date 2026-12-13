package com.oceancode.coursereview;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class CoursereviewApplication {

    public static void main(String[] args) {
        SpringApplication.run(CoursereviewApplication.class, args);
    }

}
