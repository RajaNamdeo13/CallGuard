package com.callguard.policies;

import com.callguard.domain.Models.*;
import java.util.List;
import java.util.Optional;

public interface PolicyMonitor {
    String policyId();
    Optional<Violation> onEvent(ListState state, CallEvent event);
    Optional<Violation> onFinish(ListState state);

    interface ListState {
        String callId();
    }
}
