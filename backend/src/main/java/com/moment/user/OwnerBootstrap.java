package com.moment.user;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.moment.config.OwnerProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.ZoneId;
import java.util.UUID;

@Component
public class OwnerBootstrap implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(OwnerBootstrap.class);

    private final AppUserMapper userMapper;
    private final OwnerProperties properties;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public OwnerBootstrap(
            AppUserMapper userMapper,
            OwnerProperties properties,
            PasswordEncoder passwordEncoder,
            Clock clock
    ) {
        this.userMapper = userMapper;
        this.properties = properties;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (properties.getEmail() == null || properties.getEmail().isBlank()
                || properties.getPassword() == null || properties.getPassword().isBlank()) {
            log.warn("Moment owner credentials are not configured; login is disabled");
            return;
        }
        if (properties.getPassword().length() < 12 || properties.getEmail().length() > 100) {
            throw new IllegalStateException(
                    "Moment owner password must be at least 12 characters and email at most 100 characters"
            );
        }

        ZoneId.of(properties.getTimezone());
        String email = properties.getEmail().trim().toLowerCase();
        AppUser existing = userMapper.selectOne(new LambdaQueryWrapper<AppUser>()
                .eq(AppUser::getEmail, email));
        if (existing == null) {
            userMapper.insert(AppUser.create(
                    UUID.randomUUID().toString(),
                    email,
                    passwordEncoder.encode(properties.getPassword()),
                    properties.getTimezone(),
                    clock.instant()
            ));
            log.info("Created the Moment owner account for {}", email);
        }
    }
}
