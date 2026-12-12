package com.hrmanager.integration.wecom;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeComRetryPolicyTest {

    private final WeComRetryPolicy policy = new WeComRetryPolicy(Arrays.asList(10, 60, 300), 4);

    @Test
    void delayGrowsThenRepeatsTheLastInterval() {
        assertEquals(10, policy.delaySeconds(1));
        assertEquals(60, policy.delaySeconds(2));
        assertEquals(300, policy.delaySeconds(3));
        assertEquals(300, policy.delaySeconds(4));
    }

    @Test
    void givesUpAfterTheMaximumAttempts() {
        assertFalse(policy.isFinal(3, true));
        assertTrue(policy.isFinal(4, true));
    }

    @Test
    void permanentErrorsAreNeverRetried() {
        assertTrue(policy.isFinal(1, false));
    }

    @Test
    void emptyDelaysFallBackToOneMinute() {
        assertEquals(60, new WeComRetryPolicy(null, 3).delaySeconds(1));
    }
}
