package com.seelantech.orders;

import org.springframework.boot.SpringApplication;

/** Starts the service with an emulator: {@code ./gradlew bootTestRun}. */
public class TestOrdersApplication {

    public static void main(String[] args) {
        SpringApplication.from(OrdersApplication::main).with(EmulatorConfig.class).run(args);
    }
}
