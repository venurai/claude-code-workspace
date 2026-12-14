package com.javadevmate.mcp.tools.server;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.stereotype.Component;

@Component
public class ServerInfoTools {

    @McpTool(name = "get_server_info", description = "Return information about the JavaDevMate MCP server")
    public String getServerInfo(){
        return "JavaDevMate MCP Server is running!";
    }

    @McpTool(name = "get_server_version", description = "Returns the JavaDevMate MCP server version")
    public String getServerVersion(){
        return "JavaDevMate MCP\nVersion: 0.0.1";
    }

    @McpTool(name = "get_java_runtime_info", description = "Returns Java runtime and operating system information")
    public String getJavaRuntimeInfo(){
        return """
                Java Runtime Information
                
                Java Version: %s
                Java Vendor: %s
                Operating System: %s
                """.formatted(
                        System.getProperty("java.version"),
                        System.getProperty("java.vendor"),
                        System.getProperty("os.name")

        );
    }
}
