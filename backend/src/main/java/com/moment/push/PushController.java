package com.moment.push;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.moment.user.AppUser;
import com.moment.user.UserService;
import com.moment.web.ApiException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/push")
public class PushController {
    private final PushProperties properties;
    private final PushSubscriptionMapper subscriptionMapper;
    private final UserService userService;
    private final PushEndpointPolicy endpointPolicy;
    private final Clock clock;

    public PushController(
            PushProperties properties,
            PushSubscriptionMapper subscriptionMapper,
            UserService userService,
            PushEndpointPolicy endpointPolicy,
            Clock clock
    ) {
        this.properties = properties;
        this.subscriptionMapper = subscriptionMapper;
        this.userService = userService;
        this.endpointPolicy = endpointPolicy;
        this.clock = clock;
    }

    @GetMapping("/public-key")
    Map<String, String> publicKey() {
        return Map.of("publicKey", properties.getPublicKey() == null ? "" : properties.getPublicKey());
    }

    @PostMapping("/subscriptions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void subscribe(
            Authentication authentication,
            @RequestHeader(value = "User-Agent", required = false) String userAgent,
            @Valid @RequestBody SubscriptionRequest request
    ) {
        AppUser owner = userService.requireOwner(authentication);
        if (!endpointPolicy.isAllowed(request.endpoint())) {
            throw new ApiException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "PUSH_ENDPOINT_REJECTED",
                    "推送订阅地址不受支持"
            );
        }
        PushSubscription existing = subscriptionMapper.selectOne(
                new LambdaQueryWrapper<PushSubscription>()
                        .eq(PushSubscription::getOwnerId, owner.getId())
                        .eq(PushSubscription::getEndpoint, request.endpoint())
        );
        if (existing != null) {
            subscriptionMapper.deleteById(existing.getId());
        }
        subscriptionMapper.insert(PushSubscription.create(
                owner.getId(),
                request.endpoint(),
                request.keys().p256dh(),
                request.keys().auth(),
                userAgent,
                clock.instant()
        ));
    }

    @DeleteMapping("/subscriptions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void unsubscribe(Authentication authentication, @PathVariable UUID id) {
        AppUser owner = userService.requireOwner(authentication);
        subscriptionMapper.delete(new LambdaQueryWrapper<PushSubscription>()
                .eq(PushSubscription::getId, id)
                .eq(PushSubscription::getOwnerId, owner.getId()));
    }

    public record SubscriptionRequest(
            @NotBlank @Size(max = 2048) String endpoint,
            @NotNull @Valid Keys keys
    ) {
    }

    public record Keys(
            @NotBlank @Size(max = 255) String p256dh,
            @NotBlank @Size(max = 255) String auth
    ) {
    }
}
