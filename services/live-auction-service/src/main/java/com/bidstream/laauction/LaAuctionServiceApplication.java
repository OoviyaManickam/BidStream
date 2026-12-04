package com.bidstream.laauction;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class LaAuctionServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(LaAuctionServiceApplication.class, args);
    }
}
