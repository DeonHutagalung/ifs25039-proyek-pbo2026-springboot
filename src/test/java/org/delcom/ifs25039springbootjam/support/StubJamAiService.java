package org.delcom.ifs25039springbootjam.support;

import org.delcom.ifs25039springbootjam.domain.entity.AiGeneratedStep;
import org.delcom.ifs25039springbootjam.domain.entity.Trip;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;
import org.delcom.ifs25039springbootjam.domain.repository.IJamAiService;
import org.delcom.ifs25039springbootjam.domain.time.TimezoneCalculation;

import java.util.ArrayList;
import java.util.List;

/** Stub IJamAiService untuk unit test tanpa jaringan. */
public class StubJamAiService implements IJamAiService {

    private List<AiGeneratedStep> nextResponse = List.of();
    private DomainException nextError;
    private TimezoneCalculation lastCalculation;

    public void willReturn(List<AiGeneratedStep> steps) {
        this.nextResponse = new ArrayList<>(steps);
        this.nextError = null;
    }

    public void willThrow(DomainException error) {
        this.nextError = error;
    }

    public TimezoneCalculation lastCalculation() {
        return lastCalculation;
    }

    @Override
    public List<AiGeneratedStep> generatePlan(Trip trip, TimezoneCalculation calculation, String prompt)
            throws DomainException {
        this.lastCalculation = calculation;
        if (nextError != null) {
            throw nextError;
        }
        return nextResponse;
    }
}
