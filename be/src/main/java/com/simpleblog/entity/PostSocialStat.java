package com.simpleblog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** The {@code TB_POST_SOCIAL_STAT} table, see be/DBSCHEMA.md: the number of valid likes of a post, from its first like on. */
@Entity
@Table(name = "TB_POST_SOCIAL_STAT")
public class PostSocialStat {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ID")
	private Long id;

	@Column(name = "POST_ID")
	private Long postId;

	@Column(name = "SOCIAL_COUNT")
	private int socialCount;

	protected PostSocialStat() {
	}

	/** The count of a post's first like. */
	public static PostSocialStat of(long postId, int socialCount) {
		PostSocialStat stat = new PostSocialStat();
		stat.postId = postId;
		stat.socialCount = socialCount;
		return stat;
	}

	public Long postId() {
		return this.postId;
	}

	public int socialCount() {
		return this.socialCount;
	}

}
