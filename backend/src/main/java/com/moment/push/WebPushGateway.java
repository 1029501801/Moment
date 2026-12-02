package com.moment.push;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import org.apache.http.HttpResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
public class WebPushGateway implements PushGateway {
    private static final Logger log = LoggerFactory.getLogger(WebPushGateway.class);

    private final PushSubscriptionMapper subscriptionMapper;
    private final PushProperties properties;
    private final Clock clock;
    private final PushEndpointPolicy endpointPolicy;
    private final PushPayloadFactory payloadFactory;
    private final PushService pushService;

    public WebPushGateway(
            PushSubscriptionMapper subscriptionMapper,
            PushProperties properties,
            PushEndpointPolicy endpointPolicy,
            PushPayloadFactory payloadFactory,
            Clock clock
    ) {
        this.subscriptionMapper = subscriptionMapper;
        this.properties = properties;
        this.endpointPolicy = endpointPolicy;
        this.payloadFactory = payloadFactory;
        this.clock = clock;
        this.pushService = createService(properties);
    }

    @Override
    public boolean sendToOwner(String ownerId, String title, UUID taskId) {
        List<PushSubscription> subscriptions = subscriptionMapper.selectList(
                new LambdaQueryWrapper<PushSubscription>()
                        .eq(PushSubscription::getOwnerId, ownerId)
        );
        if (subscriptions.isEmpty()) {
            return true;
        }
        if (pushService == null) {
            log.warn("Push delivery skipped because VAPID keys are not configured");
            return false;
        }

        String payload = payloadFactory.create(title, taskId);
        boolean anyDelivered = false;
        for (PushSubscription subscription : subscriptions) {
            if (!endpointPolicy.isAllowed(subscription.getEndpoint())) {
                log.warn("Ignoring a push subscription with a disallowed endpoint");
                continue;
            }
            try {
                Notification notification = new Notification(
                        subscription.getEndpoint(),
                        subscription.getP256dh(),
                        subscription.getAuth(),
                        payload
                );
                HttpResponse response = pushService.send(notification);
                int status = response.getStatusLine().getStatusCode();
                if (status >= 200 && status < 300) {
                    anyDelivered = true;
                    subscription.setLastSuccessAt(clock.instant());
                    subscriptionMapper.updateById(subscription);
                } else if (status == 404 || status == 410) {
                    subscriptionMapper.deleteById(subscription.getId());
                }
            } catch (Exception exception) {
                log.warn("Web Push delivery failed for subscription {}", subscription.getId(), exception);
            }
        }
        return anyDelivered;
    }

    private PushService createService(PushProperties pushProperties) {
        if (pushProperties.getPublicKey() == null || pushProperties.getPublicKey().isBlank()
                || pushProperties.getPrivateKey() == null || pushProperties.getPrivateKey().isBlank()) {
            return null;
        }
        try {
            return new PushService(
                    pushProperties.getPublicKey(),
                    pushProperties.getPrivateKey(),
                    pushProperties.getSubject()
            );
        } catch (Exception exception) {
            throw new IllegalStateException("Invalid VAPID configuration", exception);
        }
    }

}
