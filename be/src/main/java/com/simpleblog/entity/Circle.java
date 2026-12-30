package com.simpleblog.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * The {@code TB_CIRCLE} table: a team's space, its name, its description and the co-editing default of the posts listed in it.
 * {@code slug} is unique and does not change after creation; {@code createdDate} is KST.
 */
@Entity
@Table(name = "TB_CIRCLE")
public class Circle {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ID")
	private Long id;

	@Column(name = "SLUG")
	private String slug;

	@Column(name = "NAME")
	private String name;

	@Column(name = "DESCRIPTION")
	private String description;

	@Column(name = "ALLOW_COEDIT", nullable = false)
	private boolean allowCoedit;

	@Column(name = "CREATED_DATE")
	private LocalDateTime createdDate;

	protected Circle() {
	}

	/** A circle with this slug, named as given, created at {@code now}. */
	public static Circle of(String slug, String name, String description, boolean allowCoedit, LocalDateTime now) {
		Circle circle = new Circle();
		circle.slug = slug;
		circle.name = name;
		circle.description = description;
		circle.allowCoedit = allowCoedit;
		circle.createdDate = now;
		return circle;
	}

	/** Replaces the name, the description and the co-editing default; the slug stays. */
	public void change(String newName, String newDescription, boolean newAllowCoedit) {
		this.name = newName;
		this.description = newDescription;
		this.allowCoedit = newAllowCoedit;
	}

	public Long id() {
		return this.id;
	}

	public String slug() {
		return this.slug;
	}

	public String name() {
		return this.name;
	}

	public String description() {
		return this.description;
	}

	public boolean allowCoedit() {
		return this.allowCoedit;
	}

	public LocalDateTime createdDate() {
		return this.createdDate;
	}

}
