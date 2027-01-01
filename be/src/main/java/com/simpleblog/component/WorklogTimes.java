package com.simpleblog.component;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

/** Reads the date-times of the worklog tools: RFC 3339 with an offset, stored as KST in whole seconds. */
public final class WorklogTimes {

	public static final ZoneId KST = ZoneId.of("Asia/Seoul");

	private WorklogTimes() {
	}

	/**
	 * The KST date-time of a value with an offset, or of one without: that is already KST, as a worklog answers its times. A fraction of a
	 * second is dropped.
	 */
	public static LocalDateTime kstOrLocal(String value) {
		try {
			return kstOf(value);
		}
		catch (DateTimeParseException ex) {
			return LocalDateTime.parse(value).truncatedTo(ChronoUnit.SECONDS);
		}
	}

	/** The KST date-time of an RFC 3339 value; a fraction of a second is dropped. */
	public static LocalDateTime kstOf(String value) {
		return OffsetDateTime.parse(value).atZoneSameInstant(KST).toLocalDateTime().truncatedTo(ChronoUnit.SECONDS);
	}

}
