package org.delcom.ifs25039springbootjam.domain.repository;

import org.delcom.ifs25039springbootjam.domain.exception.DomainException;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/** Port generik CRUD dan query predicate untuk seluruh repository domain. */
public interface IRepository<T, ID> {

    T save(T entity) throws DomainException;

    T update(T entity) throws DomainException;

    Optional<T> findById(ID id) throws DomainException;

    List<T> findAll() throws DomainException;

    void deleteById(ID id) throws DomainException;

    default List<T> findBy(Predicate<T> predicate) throws DomainException {
        return findAll().stream().filter(predicate).toList();
    }
}
