package com.callguard.engine;

import com.callguard.domain.Models.*;
import java.util.List;

public final class OfflineEvaluator {
    public List<Violation> evaluate(List<CallEvent> events) { return VerificationEngine.evaluate(events); }
}
