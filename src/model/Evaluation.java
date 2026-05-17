package model;

import java.sql.Timestamp;

public class Evaluation {
    private int id;
    private int problemId;
    private int coverageScore;
    private int discriminationScore;
    private int stressScore;
    private int overallScore;
    private String notes;
    private Timestamp evaluatedAt;

    public Evaluation() {}


    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getProblemId() { return problemId; }
    public void setProblemId(int problemId) { this.problemId = problemId; }
    public int getCoverageScore() { return coverageScore; }
    public void setCoverageScore(int coverageScore) { this.coverageScore = coverageScore; }
    public int getDiscriminationScore() { return discriminationScore; }
    public void setDiscriminationScore(int discriminationScore) { this.discriminationScore = discriminationScore; }
    public int getStressScore() { return stressScore; }
    public void setStressScore(int stressScore) { this.stressScore = stressScore; }
    public int getOverallScore() { return overallScore; }
    public void setOverallScore(int overallScore) { this.overallScore = overallScore; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Timestamp getEvaluatedAt() { return evaluatedAt; }
    public void setEvaluatedAt(Timestamp evaluatedAt) { this.evaluatedAt = evaluatedAt; }

    public void computeOverallScore() {
        this.overallScore = (int) Math.round(
                coverageScore       * 0.3 +
                        discriminationScore * 0.5 +
                        stressScore         * 0.2
        );
    }

    @Override
    public String toString() {
        return "Overall: " + overallScore + "/100";
    }
}