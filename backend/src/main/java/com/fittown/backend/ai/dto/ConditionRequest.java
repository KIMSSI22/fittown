package com.fittown.backend.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** @param text 원하는 동네 조건. 예: "아이 키우기 좋은 조용한 동네" */
public record ConditionRequest(@NotBlank @Size(max = 200) String text) {}