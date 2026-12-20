package org.delcom.ifs25039springbootjam.domain.repository;

import org.delcom.ifs25039springbootjam.domain.entity.Trip;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;

import java.util.List;

/** Port repository untuk entitas Trip. */
public interface ITripRepository extends IRepository<Trip, Integer> {

    List<Trip> findByUserId(int userId) throws DomainException;
}
