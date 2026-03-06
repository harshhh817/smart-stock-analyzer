package com.smartstock.analyzer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SmartStockAnalyzerApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmartStockAnalyzerApplication.class, args);
    }
}
