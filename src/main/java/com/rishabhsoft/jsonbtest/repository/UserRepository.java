package com.rishabhsoft.jsonbtest.repository;

import com.rishabhsoft.jsonbtest.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    List<User> findByActiveTrue();

    /**
     * Approach 2: extract one JSONB field for one user, with a JSONB filter in WHERE.
     * PostgreSQL operators: ->> reads a key as text, used in SELECT and WHERE.
     */
    @Query(value = """
            SELECT u.extra_data ->> :field
            FROM users u
            WHERE u.id = :userId
              AND u.extra_data ->> :whereField = :whereValue
            """, nativeQuery = true)
    Optional<String> findExtraDataFieldForUserMatchingJsonCondition(
            @Param("userId") Long userId,
            @Param("field") String field,
            @Param("whereField") String whereField,
            @Param("whereValue") String whereValue);

    /**
     * Approach 3: compute using PostgreSQL JSONB functions in SQL, return one scalar via JPA.
     */
    @Query(value = """
            SELECT COALESCE((u.extra_data ->> 'bonus')::numeric, 0)
                 + COALESCE((u.extra_data ->> 'commission')::numeric, 0)
                 + COALESCE((u.extra_data #>> '{metrics,score}')::numeric, 0)
            FROM users u
            WHERE u.id = :userId
            """, nativeQuery = true)
    Optional<BigDecimal> calculateTotalCompensationInDb(@Param("userId") Long userId);
}
