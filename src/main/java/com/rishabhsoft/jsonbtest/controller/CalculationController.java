package com.rishabhsoft.jsonbtest.controller;

import com.rishabhsoft.jsonbtest.dto.CalculationResult;
import com.rishabhsoft.jsonbtest.service.CalculationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/calculations/users/{userId}")
public class CalculationController {

    private final CalculationService calculationService;

    public CalculationController(CalculationService calculationService) {
        this.calculationService = calculationService;
    }

    /**
     * Approach 1: full entity via JPA, calculate in Java.
     */
    @GetMapping("/via-entity")
    public CalculationResult viaEntity(@PathVariable Long userId) {
        return calculationService.calculateFromEntity(userId);
    }

    /**
     * Approach 2: fetch one JSONB field for one user with JSONB WHERE clause, calculate in Java.
     */
    @GetMapping("/via-field-projection")
    public CalculationResult viaFieldProjection(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "bonus") String field,
            @RequestParam(defaultValue = "department") String whereField,
            @RequestParam(defaultValue = "Engineering") String whereValue) {
        return calculationService.calculateFromFieldProjection(userId, field, whereField, whereValue);
    }

    /**
     * Approach 3: PostgreSQL JSONB functions inside JPA native query.
     */
    @GetMapping("/via-db-function")
    public CalculationResult viaDbFunction(@PathVariable Long userId) {
        return calculationService.calculateInDatabase(userId);
    }
}
