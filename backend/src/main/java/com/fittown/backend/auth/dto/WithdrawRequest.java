package com.fittown.backend.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record WithdrawRequest(@NotBlank String currentPassword) {}