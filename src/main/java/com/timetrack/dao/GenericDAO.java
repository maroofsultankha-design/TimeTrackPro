package com.timetrack.dao;

import com.timetrack.exception.DatabaseException;
import java.util.List;
import java.util.Optional;

/**
 * Generic CRUD contract implemented by every DAO (generics + interfaces).
 * @param <T> entity type handled by the DAO
 */
public interface GenericDAO<T> {
    /** Inserts the item and returns its generated id. */
    int add(T item) throws DatabaseException;
    Optional<T> findById(int id) throws DatabaseException;
    List<T> findAll() throws DatabaseException;
    boolean update(T item) throws DatabaseException;
    boolean delete(int id) throws DatabaseException;
}
