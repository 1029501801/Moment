package com.moment.push;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PushEndpointPolicyTest {
    private final PushEndpointPolicy policy = new PushEndpointPolicy();

    @Test
    void acceptsHttpsChromePushEndpoint() {
        assertThat(policy.isAllowed("https://fcm.googleapis.com/wp/device-token")).isTrue();
    }

    @Test
    void acceptsWindowsNotificationSubdomain() {
        assertThat(policy.isAllowed("https://wns2-par02p.notify.windows.com/w/device")).isTrue();
    }

    @Test
    void rejectsHttpEndpoint() {
        assertThat(policy.isAllowed("http://fcm.googleapis.com/wp/device-token")).isFalse();
    }

    @Test
    void rejectsPrivateOrUnrelatedHosts() {
        assertThat(policy.isAllowed("https://127.0.0.1/internal")).isFalse();
        assertThat(policy.isAllowed("https://example.com/collect")).isFalse();
    }

    @Test
    void rejectsCredentialsOrUnexpectedPort() {
        assertThat(policy.isAllowed("https://user:pass@fcm.googleapis.com/wp/token")).isFalse();
        assertThat(policy.isAllowed("https://fcm.googleapis.com:8443/wp/token")).isFalse();
    }
}
