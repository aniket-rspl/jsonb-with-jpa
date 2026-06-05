package com.rishabhsoft.jsonbtest.service;

import com.rishabhsoft.jsonbtest.dto.CalculationResult;
import com.rishabhsoft.jsonbtest.entity.User;
import com.rishabhsoft.jsonbtest.exception.ResourceNotFoundException;
import com.rishabhsoft.jsonbtest.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.regex.Pattern;

@Service
@Transactional(readOnly = true)
public class CalculationService {

    private static final Pattern FIELD_NAME_PATTERN = Pattern.compile("^[a-zA-Z][a-zA-Z0-9_]*$");

    private final UserRepository userRepository;

    public CalculationService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Approach 1: load full User via JPA (extraData mapped as Map), calculate in Java.
     */
    public CalculationResult calculateFromEntity(Long userId) {
        User user = getUserOrThrow(userId);
        double total = sumAllNumbers(user.getExtraData());

        return new CalculationResult(
                userId,
                "ENTITY",
                "JPA loads full User entity; extraData JSONB is mapped to Map<String,Object>; sum all numbers in Java",
                total);
    }

    /**
     * Approach 2: JPA native query fetches one JSONB field for one user with JSONB WHERE filter; calculate in Java.
     */
    public CalculationResult calculateFromFieldProjection(
            Long userId,
            String field,
            String whereField,
            String whereValue) {
        validateFieldName(field);
        validateFieldName(whereField);

        String rawValue = userRepository
                .findExtraDataFieldForUserMatchingJsonCondition(userId, field, whereField, whereValue)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No value for field '" + field + "' where extra_data."
                                + whereField + " = '" + whereValue + "' for user id: " + userId));

        double parsed = extractNumber(rawValue)
                .orElseThrow(() -> new IllegalArgumentException("Field '" + field + "' is not numeric: " + rawValue));

        // Demo Java-side calculation: 10% uplift on the fetched value
        double result = parsed * 1.10;

        return new CalculationResult(
                userId,
                "FIELD_PROJECTION",
                "JPA native query selects extra_data->>'" + field + "' with WHERE extra_data->>'"
                        + whereField + "' = '" + whereValue + "'; Java applies 10% uplift",
                result);
    }

    /**
     * Approach 3: PostgreSQL JSONB functions run inside JPA native query; DB returns final number.
     */
    public CalculationResult calculateInDatabase(Long userId) {
        getUserOrThrow(userId);

        BigDecimal total = userRepository.calculateTotalCompensationInDb(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        return new CalculationResult(
                userId,
                "DB_FUNCTION",
                "JPA native query uses PostgreSQL JSONB operators (->>, #>>) and ::numeric cast; "
                        + "DB computes bonus + commission + metrics.score",
                total.doubleValue());
    }

    private User getUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
    }

    private double sumAllNumbers(Map<String, Object> data) {
        if (data == null) {
            return 0.0;
        }

        double total = 0.0;
        for (Object value : data.values()) {
            total += sumNumbersInValue(value);
        }
        return total;
    }

    private double sumNumbersInValue(Object value) {
        OptionalDouble number = extractNumber(value);
        if (number.isPresent()) {
            return number.getAsDouble();
        }

        if (value instanceof Map<?, ?> map) {
            double nestedTotal = 0.0;
            for (Object nested : map.values()) {
                nestedTotal += sumNumbersInValue(nested);
            }
            return nestedTotal;
        }

        if (value instanceof Collection<?> collection) {
            double nestedTotal = 0.0;
            for (Object nested : collection) {
                nestedTotal += sumNumbersInValue(nested);
            }
            return nestedTotal;
        }

        return 0.0;
    }

    private OptionalDouble extractNumber(Object value) {
        if (value == null) {
            return OptionalDouble.empty();
        }
        if (value instanceof Number number) {
            return OptionalDouble.of(number.doubleValue());
        }
        if (value instanceof String text) {
            try {
                return OptionalDouble.of(Double.parseDouble(text.trim()));
            } catch (NumberFormatException ex) {
                return OptionalDouble.empty();
            }
        }
        return OptionalDouble.empty();
    }

    private void validateFieldName(String field) {
        if (field == null || !FIELD_NAME_PATTERN.matcher(field).matches()) {
            throw new IllegalArgumentException("Invalid field name: " + field);
        }
    }
}
