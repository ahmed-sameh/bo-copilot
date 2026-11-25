package com.bo.request.repo;

import com.bo.request.entity.CheckerAssignmentCursor;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CheckerAssignmentCursorRepository extends JpaRepository<CheckerAssignmentCursor, Short> {

    /** SELECT ... FOR UPDATE: holds the round-robin turn until the surrounding transaction commits. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM CheckerAssignmentCursor c WHERE c.id = :id")
    Optional<CheckerAssignmentCursor> findByIdForUpdate(@Param("id") Short id);
}
