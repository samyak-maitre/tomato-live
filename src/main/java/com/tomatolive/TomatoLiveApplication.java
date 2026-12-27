package com.tomatolive;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableJpaRepositories(basePackages = {
        "com.tomatolive.db",
        "com.tomatolive.orders",
        "com.tomatolive.payments",
        "com.tomatolive.dispatch"
})
public class TomatoLiveApplication {

    public static void main(String[] args) {
        SpringApplication.run(TomatoLiveApplication.class, args);
    }
}