package com.simpleblog.entity;

import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** The primary key of {@link PostIntegration}: the post or template and the kind of the integration, one row for each pair. */
@Embeddable
public record PostIntegrationKey(@Column(name = "POST_ID") Long postId,
		@Column(name = "INTEGRATION_TYPE") IntegrationType integrationType) implements Serializable {
}
