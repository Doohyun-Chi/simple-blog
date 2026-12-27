package com.simpleblog.component;

/**
 * A named argument of an MCP tool, as be/mcpapispec.yaml names it. Its {@link #code()} is that name, so a message about the
 * argument says the name the client sent and the code never has to be written as a literal again.
 */
public interface McpArgument {

	String code();

}
