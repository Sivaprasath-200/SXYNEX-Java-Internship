package com.swynex.library.dao;

import com.swynex.library.exception.DatabaseException;

import java.util.List;
import java.util.Optional;

/**
 * Generic repository abstraction standardizing CRUD operations across all DAOs.
 *
 * @param <T>  Domain entity type
 * @param <ID> Primary key identifier type
 */
public interface BaseRepository<T, ID> {

    T save(T entity) throws DatabaseException;

    Optional<T> findById(ID id) throws DatabaseException;

    List<T> findAll() throws DatabaseException;

    boolean update(T entity) throws DatabaseException;

    boolean deleteById(ID id) throws DatabaseException;
}
