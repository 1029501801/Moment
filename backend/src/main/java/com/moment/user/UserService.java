package com.moment.user;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class UserService {
    private final AppUserMapper userMapper;

    public UserService(AppUserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public AppUser requireOwner(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }
        AppUser user = userMapper.selectOne(new LambdaQueryWrapper<AppUser>()
                .eq(AppUser::getEmail, authentication.getName().toLowerCase()));
        if (user == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "The configured Moment owner no longer exists"
            );
        }
        return user;
    }

    public void rememberRoamingTask(AppUser user, UUID taskId) {
        user.setLastRoamingTaskId(taskId == null ? null : taskId.toString());
        userMapper.updateById(user);
    }
}
