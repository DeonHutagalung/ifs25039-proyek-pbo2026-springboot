package org.delcom.ifs25039springbootjam.domain.repository;

import org.delcom.ifs25039springbootjam.domain.entity.TimeEntry;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;

import java.util.List;

/** Port repository untuk catatan Time Bank dan audit waktu terbuang. */
public interface ITimeEntryRepository extends IRepository<TimeEntry, Integer> {

    List<TimeEntry> findByUserId(int userId) throws DomainException;
}
