package org.delcom.ifs25039springbootjam.domain.repository;

import org.delcom.ifs25039springbootjam.domain.entity.AdaptationStep;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;

import java.util.List;

/** Port repository untuk entitas AdaptationStep. */
public interface IAdaptationStepRepository extends IRepository<AdaptationStep, Integer> {

    List<AdaptationStep> findByTripId(int tripId) throws DomainException;

    List<AdaptationStep> findByUserId(int userId) throws DomainException;

    void deleteByTripId(int tripId) throws DomainException;
}
