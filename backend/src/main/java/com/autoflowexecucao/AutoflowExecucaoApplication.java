package com.autoflowexecucao;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AutoflowExecucaoApplication {

    public static void main(String[] args) {
        SpringApplication.run(AutoflowExecucaoApplication.class, args);
    }
}
