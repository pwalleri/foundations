
package com.maildock.api.dto;

import java.util.UUID;

public record ParcelDTO(
    UUID id,
    String carrier,
    String recipient,
    String status
) {}
