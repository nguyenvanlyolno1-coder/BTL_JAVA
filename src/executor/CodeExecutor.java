package executor;

public interface CodeExecutor {

    String compile(String sourceCode, String workDir);


    ExecutionResult run(String workDir, String inputData, int timeLimitMs);
}