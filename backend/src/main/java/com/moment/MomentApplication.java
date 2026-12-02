package com.moment;

import com.moment.config.OwnerProperties;
import com.moment.push.PushProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties({OwnerProperties.class, PushProperties.class})
public class MomentApplication {
    public static void main(String[] args) {
        SpringApplication.run(MomentApplication.class, args);
    }
}
