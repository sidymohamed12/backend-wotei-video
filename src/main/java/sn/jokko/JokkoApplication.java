package sn.jokko;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@ConfigurationPropertiesScan
@SpringBootApplication
public class JokkoApplication {

    public static void main(String[] args) {
        SpringApplication.run(JokkoApplication.class, args);
    }

}
