package com.simpleblog.component;

import java.util.ArrayList;
import java.util.List;

import com.simpleblog.exception.McpException;
import tools.jackson.databind.JsonNode;

/**
 * The arguments of a tool call. A value of the wrong type, a missing required one or a number outside its range is a
 * JSON-RPC invalid params error, as be/mcpapispec.yaml says; what the value then means is for the service to judge.
 * The names are the arguments of the enums of this package, so a name is never written as a literal here.
 */
public class McpArguments {

	public static final int DEFAULT_LIMIT = 10;

	public static final int MAX_LIMIT = 50;

	public static final int MAX_IDS = 100;

	private final JsonNode arguments;

	public McpArguments(JsonNode arguments) {
		if (arguments != null && !arguments.isMissingNode() && !arguments.isNull() && !arguments.isObject()) {
			throw McpException.invalidParams("arguments must be an object");
		}
		this.arguments = arguments;
	}

	public String requiredText(McpArgument name) {
		String text = optionalText(name);
		if (text == null) {
			throw McpException.invalidParams(name.code() + " is required");
		}
		return text;
	}

	/** The text of the argument, or null when it is left out. */
	public String optionalText(McpArgument name) {
		JsonNode value = valueOf(name);
		if (value == null) {
			return null;
		}
		if (!value.isString()) {
			throw McpException.invalidParams(name.code() + " must be a string");
		}
		return value.asString();
	}

	/** The object of the argument, or null when it is left out; a value that is not an object is invalid params. */
	public JsonNode optionalObject(McpArgument name) {
		JsonNode value = valueOf(name);
		if (value == null) {
			return null;
		}
		if (!value.isObject()) {
			throw McpException.invalidParams(name.code() + " must be an object");
		}
		return value;
	}

	/** The array of the argument, or null when it is left out; a value that is not an array is invalid params. */
	public JsonNode optionalArray(McpArgument name) {
		JsonNode value = valueOf(name);
		if (value == null) {
			return null;
		}
		if (!value.isArray()) {
			throw McpException.invalidParams(name.code() + " must be an array");
		}
		return value;
	}

	/** The integer of the argument, which must be given and not negative. */
	public long requiredLong(McpArgument name) {
		JsonNode value = valueOf(name);
		if (value == null) {
			throw McpException.invalidParams(name.code() + " is required");
		}
		return longOf(name, value);
	}

	/** The integer of the argument, or null when it is left out; a value that is not a non-negative integer is invalid params. */
	public Long optionalLong(McpArgument name) {
		JsonNode value = valueOf(name);
		return value == null ? null : longOf(name, value);
	}

	/** The boolean of the argument, or null when it is left out; a value that is not a boolean is invalid params. */
	public Boolean optionalBoolean(McpArgument name) {
		JsonNode value = valueOf(name);
		if (value == null) {
			return null;
		}
		if (!value.isBoolean()) {
			throw McpException.invalidParams(name.code() + " must be a boolean");
		}
		return value.booleanValue();
	}

	/** The integers of the argument, from 1 to {@link #MAX_IDS}, or null when it is left out. */
	public List<Long> optionalLongs(McpArgument name) {
		JsonNode value = valueOf(name);
		if (value == null) {
			return null;
		}
		if (!value.isArray() || value.size() < 1 || value.size() > MAX_IDS) {
			throw McpException.invalidParams(name.code() + " must be an array of 1 to " + MAX_IDS + " integers");
		}
		List<Long> longs = new ArrayList<>();
		value.forEach((item) -> longs.add(longOf(name, item)));
		return longs;
	}

	/** The texts of the argument, or null when it is left out; a value that is not an array of strings is invalid params. */
	public List<String> optionalTexts(McpArgument name) {
		JsonNode value = valueOf(name);
		if (value == null) {
			return null;
		}
		if (!value.isArray()) {
			throw McpException.invalidParams(name.code() + " must be an array of strings");
		}
		List<String> texts = new ArrayList<>();
		for (JsonNode item : value) {
			if (!item.isString()) {
				throw McpException.invalidParams(name.code() + " must be an array of strings");
			}
			texts.add(item.asString());
		}
		return texts;
	}

	private static long longOf(McpArgument name, JsonNode value) {
		if (!value.isIntegralNumber() || !value.canConvertToLong() || value.longValue() < 0) {
			throw McpException.invalidParams(name.code() + " must be a non-negative integer");
		}
		return value.longValue();
	}

	/** The limit of a list: the argument from 1 to {@link #MAX_LIMIT}, or {@link #DEFAULT_LIMIT} when it is left out. */
	public int limit() {
		JsonNode value = valueOf(ListArgument.LIMIT);
		if (value == null) {
			return DEFAULT_LIMIT;
		}
		if (!value.isIntegralNumber() || !value.canConvertToInt() || value.intValue() < 1 || value.intValue() > MAX_LIMIT) {
			throw McpException.invalidParams(ListArgument.LIMIT.code() + " must be an integer from 1 to " + MAX_LIMIT);
		}
		return value.intValue();
	}

	private JsonNode valueOf(McpArgument name) {
		if (this.arguments == null) {
			return null;
		}
		JsonNode value = this.arguments.get(name.code());
		return value == null || value.isNull() ? null : value;
	}

}
