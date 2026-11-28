package com.holidaytracker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class HolidayTrackerApplication {

    public static void main(String[] args) {
        SpringApplication.run(HolidayTrackerApplication.class, args);
    }
}
