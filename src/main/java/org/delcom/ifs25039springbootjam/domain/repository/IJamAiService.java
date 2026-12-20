package org.delcom.ifs25039springbootjam.domain.repository;

import org.delcom.ifs25039springbootjam.domain.entity.AiGeneratedStep;
import org.delcom.ifs25039springbootjam.domain.entity.Trip;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;
import org.delcom.ifs25039springbootjam.domain.time.TimezoneCalculation;

import java.util.List;

/** Port AI: menyusun jadwal adaptasi bertahap berdasarkan hasil hitungan zona waktu domain. */
public interface IJamAiService {

    List<AiGeneratedStep> generatePlan(Trip trip, TimezoneCalculation calculation, String prompt)
            throws DomainException;
}
