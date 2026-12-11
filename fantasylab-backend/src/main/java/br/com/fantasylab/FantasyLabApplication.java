package br.com.fantasylab;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class FantasyLabApplication {

    public static void main(String[] args) {
        SpringApplication.run(FantasyLabApplication.class, args);
    }
}
