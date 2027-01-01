package com.simpleblog.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * The {@code TB_POST_INTEGRATION} table: an integration connected to a post or a template (DBSCHEMA.md, "Post integration scheme").
 * A row is added when it is connected and removed when it is disconnected. {@code postId} is a logical reference to TB_POST.
 */
@Entity
@Table(name = "TB_POST_INTEGRATION")
public class PostIntegration {

	@EmbeddedId
	private PostIntegrationKey id;

	@Column(name = "CREATED_DATETIME")
	private LocalDateTime createdDatetime;

	protected PostIntegration() {
	}

	/** The integration connected to the post at {@code now}, KST. */
	public static PostIntegration of(long postId, IntegrationType type, LocalDateTime now) {
		PostIntegration row = new PostIntegration();
		row.id = new PostIntegrationKey(postId, type);
		row.createdDatetime = now;
		return row;
	}

	public Long postId() {
		return this.id.postId();
	}

	public IntegrationType type() {
		return this.id.integrationType();
	}

}
