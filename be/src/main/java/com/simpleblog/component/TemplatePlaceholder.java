package com.simpleblog.component;

import java.time.LocalDate;
import java.time.temporal.WeekFields;
import java.util.Arrays;
import java.util.Optional;
import java.util.function.BiFunction;

/**
 * The placeholders of a template's title, slug and hash tag patterns, see be/apispec.yaml. {@code {ww}} is the ISO-8601 week
 * (Monday first), whose year can differ from {@code {yyyy}} around the new year. {@code {author}} is the nick name of the user
 * who starts the post; it is empty when they have none.
 */
public enum TemplatePlaceholder {

	YEAR("yyyy", (date, nick) -> "%04d".formatted(date.getYear())),

	MONTH("mm", (date, nick) -> "%02d".formatted(date.getMonthValue())),

	DAY("dd", (date, nick) -> "%02d".formatted(date.getDayOfMonth())),

	WEEK("ww", (date, nick) -> "%02d".formatted(date.get(WeekFields.ISO.weekOfWeekBasedYear()))),

	AUTHOR("author", (date, nick) -> nick);

	private final String name;

	private final BiFunction<LocalDate, String, String> value;

	TemplatePlaceholder(String name, BiFunction<LocalDate, String, String> value) {
		this.name = name;
		this.value = value;
	}

	/** The placeholder as written in a pattern, with its braces. */
	public String token() {
		return "{" + this.name + "}";
	}

	/** The text the placeholder stands for on this date, for the user with this nick name. */
	public String filledWith(LocalDate date, String nick) {
		return this.value.apply(date, nick);
	}

	/** The placeholder with this name (the text between the braces), empty for any other name. */
	public static Optional<TemplatePlaceholder> named(String name) {
		return Arrays.stream(values()).filter((placeholder) -> placeholder.name.equals(name)).findFirst();
	}

}
