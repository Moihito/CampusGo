package com.campusgo;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@MapperScan("com.campusgo.mapper")
@SpringBootApplication
public class CampusGoApplication {

    public static void main(String[] args) {
        SpringApplication.run(CampusGoApplication.class, args);
    }
}
