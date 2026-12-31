package com.simpleblog.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * The {@code TB_CIRCLE_POST} table: a post listed in a circle. One post may be listed in several circles. {@code postId} and
 * {@code circleId} are logical references; {@code listedDatetime} is KST.
 */
@Entity
@Table(name = "TB_CIRCLE_POST")
public class CirclePost {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ID")
	private Long id;

	@Column(name = "POST_ID")
	private Long postId;

	@Column(name = "CIRCLE_ID")
	private Long circleId;

	@Column(name = "LISTED_DATETIME")
	private LocalDateTime listedDatetime;

	@Column(name = "ALLOW_COEDIT")
	private boolean allowCoedit;

	protected CirclePost() {
	}

	/** The post listed in the circle at {@code now}, with the co-editing default of the circle. */
	public static CirclePost of(long circleId, long postId, LocalDateTime now, boolean allowCoedit) {
		CirclePost link = new CirclePost();
		link.circleId = circleId;
		link.postId = postId;
		link.listedDatetime = now;
		link.allowCoedit = allowCoedit;
		return link;
	}

	public Long postId() {
		return this.postId;
	}

	public Long circleId() {
		return this.circleId;
	}

	/** When the post was listed in the circle; only the comments made after it are shown. */
	public LocalDateTime listedDatetime() {
		return this.listedDatetime;
	}

	/** Whether the members who hold EDIT in the circle may update the body of the post. */
	public boolean allowCoedit() {
		return this.allowCoedit;
	}

	public void changeCoedit(boolean allowCoedit) {
		this.allowCoedit = allowCoedit;
	}

}
