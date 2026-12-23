package com.fittown.backend.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** @param question 예: "유성구에서 유치원 보낼만한 동네 추천해줘" */
public record ChatRequest(@NotBlank @Size(max = 200) String question) {
}