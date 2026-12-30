package com.simpleblog.entity;

import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * The {@code TB_POST_ACL} table: the co-editing permissions a circle member has on one post. The rows of a member are removed when
 * the member leaves or is removed from the circle; the post itself is kept. All references are logical.
 */
@Entity
@Table(name = "TB_POST_ACL")
public class PostAcl {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ID")
	private Long id;

	@Column(name = "POST_ID")
	private Long postId;

	@Column(name = "CIRCLE_ID")
	private Long circleId;

	@Column(name = "USER_ID")
	private Long userId;

	@Convert(converter = CirclePermissionSetConverter.class)
	@Column(name = "PERMISSIONS")
	private Set<CirclePermission> permissions;

	protected PostAcl() {
	}

}
