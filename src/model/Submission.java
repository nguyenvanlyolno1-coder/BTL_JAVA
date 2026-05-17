package model;

import java.sql.Timestamp;

public class Submission {
    private int id;
    private int problemId;
    private String code;
    private String language;
    private String expectedVerdict;
    private String actualVerdict;
    private int passedCount;
    private int totalCount;
    private Timestamp submittedAt;
private String judgeMode;
    public Submission() {}

    public String getJudgeMode(){ return judgeMode;}
    public void setJudgeMode(String jm){ judgeMode=jm;}
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getProblemId() { return problemId; }
    public void setProblemId(int problemId) { this.problemId = problemId; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public String getExpectedVerdict() { return expectedVerdict; }
    public void setExpectedVerdict(String expectedVerdict) { this.expectedVerdict = expectedVerdict; }
    public String getActualVerdict() { return actualVerdict; }
    public void setActualVerdict(String actualVerdict) { this.actualVerdict = actualVerdict; }
    public int getPassedCount() { return passedCount; }
    public void setPassedCount(int passedCount) { this.passedCount = passedCount; }
    public int getTotalCount() { return totalCount; }
    public void setTotalCount(int totalCount) { this.totalCount = totalCount; }
    public Timestamp getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Timestamp submittedAt) { this.submittedAt = submittedAt; }

    public double getPassRate() {
        if (totalCount == 0) return 0.0;
        return (double) passedCount / totalCount;
    }

    @Override
    public String toString() {
        return language + " | " + expectedVerdict +
                " | " + passedCount + "/" + totalCount;
    }
}