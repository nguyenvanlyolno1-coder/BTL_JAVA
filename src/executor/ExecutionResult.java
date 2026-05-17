package executor;

public class ExecutionResult {
    private String verdict;
    private String output;
    private String error;
    private long timeUsedMs;

    public ExecutionResult(String verdict, String output, String error, long timeUsedMs) {
        this.verdict = verdict;
        this.output = output;
        this.error = error;
        this.timeUsedMs = timeUsedMs;
    }

    public String getVerdict() { return verdict; }
    public String getOutput() { return output; }
    public String getError() { return error; }
    public long getTimeUsedMs() { return timeUsedMs; }
}