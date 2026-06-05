package com.rishabhsoft.jsonbtest.dto;

public class CalculationResult {

    private Long userId;
    private String approach;
    private String description;
    private Object result;

    public CalculationResult() {
    }

    public CalculationResult(Long userId, String approach, String description, Object result) {
        this.userId = userId;
        this.approach = approach;
        this.description = description;
        this.result = result;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getApproach() {
        return approach;
    }

    public void setApproach(String approach) {
        this.approach = approach;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Object getResult() {
        return result;
    }

    public void setResult(Object result) {
        this.result = result;
    }
}
