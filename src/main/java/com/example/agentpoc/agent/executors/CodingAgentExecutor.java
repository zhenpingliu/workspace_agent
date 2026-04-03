package com.example.agentpoc.agent.executors;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.example.agentpoc.agent.AgentExecutionContext;
import com.example.agentpoc.agent.AgentExecutor;
import com.example.agentpoc.agent.AgentRole;
import com.example.agentpoc.config.CodingAgentProperties;
import com.example.agentpoc.llm.LlmClient;

@Component
public class CodingAgentExecutor implements AgentExecutor {

    private static final Logger log = LoggerFactory.getLogger(CodingAgentExecutor.class);

    private final LlmClient llmClient;
    private final CodingAgentProperties codingAgentProperties;

    public CodingAgentExecutor(LlmClient llmClient,
                               CodingAgentProperties codingAgentProperties) {
        this.llmClient = llmClient;
        this.codingAgentProperties = codingAgentProperties;
    }

    @Override
    public AgentRole role() {
        return AgentRole.CODING;
    }

    @Override
    public String execute(AgentExecutionContext context) {
        String input = context.getOutput(AgentRole.ARCHITECTURE);
        if (codingAgentProperties.getMode() == CodingAgentProperties.Mode.VSCODE_COMMAND) {
            return runWithVscodeCommand(context, input);
        }
        String prompt = "根据架构建议给出编码实施方案和关键改动点：\n" + input;
        return llmClient.generate("你是编码实现智能体。", prompt, context.getTraceId());
    }

    private String runWithVscodeCommand(AgentExecutionContext context, String architectureInput) {
        String command = blankToEmpty(codingAgentProperties.getCommand());
        if (command.isBlank()) {
            return "[CODING][VSCODE_COMMAND] 未配置 coding-agent.command，未执行实际编码。";
        }

        Path workspace = Path.of(blankToEmpty(codingAgentProperties.getWorkspacePath()).isBlank()
            ? "."
            : codingAgentProperties.getWorkspacePath()).toAbsolutePath().normalize();

        try {
            Files.createDirectories(workspace);
        } catch (IOException ex) {
            return "[CODING][VSCODE_COMMAND] workspacePath 不可用: " + workspace + ", error=" + ex.getMessage();
        }

        ProcessResult codingResult = runCommand(
            command,
            workspace,
            codingAgentProperties.getCommandTimeoutSeconds(),
            context,
            architectureInput
        );

        String verifyCommand = blankToEmpty(codingAgentProperties.getVerifyCommand());
        ProcessResult verifyResult = null;
        if (!verifyCommand.isBlank()) {
            verifyResult = runCommand(
                verifyCommand,
                workspace,
                codingAgentProperties.getVerifyTimeoutSeconds(),
                context,
                architectureInput
            );
        }

        StringBuilder sb = new StringBuilder();
        sb.append("[CODING][VSCODE_COMMAND] 已执行实际命令\n");
        sb.append("time: ").append(Instant.now()).append("\n");
        sb.append("workspace: ").append(workspace).append("\n");
        sb.append("command: ").append(command).append("\n");
        sb.append("commandExitCode: ").append(codingResult.exitCode).append("\n");
        sb.append("commandSuccess: ").append(codingResult.success).append("\n\n");
        sb.append("commandOutput:\n").append(truncate(codingResult.output, 4000)).append("\n");

        if (verifyResult != null) {
            sb.append("\nverifyCommand: ").append(verifyCommand).append("\n");
            sb.append("verifyExitCode: ").append(verifyResult.exitCode).append("\n");
            sb.append("verifySuccess: ").append(verifyResult.success).append("\n\n");
            sb.append("verifyOutput:\n").append(truncate(verifyResult.output, 2500)).append("\n");
        }

        if (!codingResult.success) {
            sb.append("\n结论: 编码命令执行失败，请检查 command 或 Bridge 脚本。\n");
        } else if (verifyResult != null && !verifyResult.success) {
            sb.append("\n结论: 编码命令执行成功，但验证失败，请修复后重试。\n");
        } else {
            sb.append("\n结论: 编码命令执行成功，且验证通过。\n");
        }
        return sb.toString();
    }

    private ProcessResult runCommand(String command,
                                     Path workspace,
                                     int timeoutSeconds,
                                     AgentExecutionContext context,
                                     String architectureInput) {
        List<String> shell = buildShellCommand(command);
        ProcessBuilder pb = new ProcessBuilder(shell);
        pb.directory(workspace.toFile());
        pb.redirectErrorStream(true);

        Map<String, String> env = pb.environment();
        env.put("AGENT_REQUEST_ID", blankToEmpty(context.getRequestId()));
        env.put("AGENT_TRACE_ID", blankToEmpty(context.getTraceId()));
        env.put("AGENT_ORIGINAL_TASK", blankToEmpty(context.getOriginalTask()));
        env.put("AGENT_ARCH_OUTPUT", blankToEmpty(architectureInput));

        try {
            Process process = pb.start();
            boolean finished = process.waitFor(Math.max(timeoutSeconds, 1), TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return new ProcessResult(false, -1, "Command timeout after " + timeoutSeconds + "s");
            }

            byte[] outBytes = process.getInputStream().readAllBytes();
            String output = new String(outBytes, StandardCharsets.UTF_8);
            int exit = process.exitValue();
            return new ProcessResult(exit == 0, exit, output);
        } catch (Exception ex) {
            log.warn("coding command execution failed, command={}, traceId={}, error={}",
                command,
                context.getTraceId(),
                ex.getMessage());
            return new ProcessResult(false, -1, "Command execution error: " + ex.getMessage());
        }
    }

    private List<String> buildShellCommand(String command) {
        String os = System.getProperty("os.name", "").toLowerCase();
        List<String> parts = new ArrayList<>();
        if (os.contains("win")) {
            parts.add("powershell");
            parts.add("-NoProfile");
            parts.add("-Command");
            String wrapped = "[Console]::InputEncoding=[System.Text.UTF8Encoding]::new();"
                + "[Console]::OutputEncoding=[System.Text.UTF8Encoding]::new();"
                + "$OutputEncoding=[System.Text.UTF8Encoding]::new();"
                + "chcp 65001 > $null;"
                + command;
            parts.add(wrapped);
            return parts;
        }
        parts.add("/bin/sh");
        parts.add("-lc");
        parts.add(command);
        return parts;
    }

    private String truncate(String text, int maxLength) {
        String normalized = blankToEmpty(text);
        if (normalized.length() <= maxLength) {
            return normalized;
        }
        return normalized.substring(0, maxLength) + "...";
    }

    private String blankToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static final class ProcessResult {
        private final boolean success;
        private final int exitCode;
        private final String output;

        private ProcessResult(boolean success, int exitCode, String output) {
            this.success = success;
            this.exitCode = exitCode;
            this.output = output;
        }
    }
}
