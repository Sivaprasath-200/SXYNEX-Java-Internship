package com.swynex.library.model;

import java.time.LocalDateTime;

/**
 * Contract for domain entities tracking creation and modification timestamps.
 */
public interface Auditable {

    LocalDateTime getCreatedAt();

    LocalDateTime getUpdatedAt();
}
