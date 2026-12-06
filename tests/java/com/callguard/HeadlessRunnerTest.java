package com.callguard;

import com.callguard.domain.Models.CallEvent;
import com.callguard.engine.VerificationEngine;
import com.callguard.evaluation.SyntheticTraceFactory;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeadlessRunnerTest {
    @Test
    void sampleDetectsAccountFetchBeforeIdentityVerification() {
        List<CallEvent> trace = SyntheticTraceFactory.vulnerableSample();

        var findings = VerificationEngine.evaluate(trace);

        assertEquals(1, findings.size());
        assertEquals("P1", findings.getFirst().policyId());
        assertEquals("event-sample-call-3", findings.getFirst().triggerEventId());
    }

    @Test
    void generatedCompliantWorkloadHasStableCallsAndNoFindings() {
        var firstRun = SyntheticTraceFactory.compliantWorkload(8);
        var repeatedRun = SyntheticTraceFactory.compliantWorkload(8);

        assertEquals(firstRun, repeatedRun);
        assertEquals(8, firstRun.size());
        assertTrue(firstRun.stream().allMatch(trace -> VerificationEngine.evaluate(trace).isEmpty()));
    }
}
