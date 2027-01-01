package com.simpleblog.component;

/** The named arguments of the architecture decision tools, as mcpapispec.yaml names them. The slug is {@link PostKeyArgument#SLUG}. */
public enum DecisionRecordArgument implements McpArgument {

	ISSUE_ID("issueId"),
	DECISION_ID("decisionId"),
	QUESTION("question"),
	CONTENT("content"),
	RATIONALE("rationale"),
	CONTEXT_ANCHOR("contextAnchor"),
	CONTEXT_VERSION("contextVersion"),
	STATUS("status"),
	CURRENT_STATUS("currentStatus"),
	REPLACEMENT("replacement"),
	AGENT_NAME("agentName"),
	FILTER("filter"),
	AFTER("after"),
	ANCHOR("anchor"),
	VERSION("version");

	private final String code;

	DecisionRecordArgument(String code) {
		this.code = code;
	}

	@Override
	public String code() {
		return this.code;
	}

}
