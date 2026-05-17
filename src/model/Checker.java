package model;

public class Checker {
    private int id;
    private int problemId;
    private String checkerCode;
    private String checkerType;
    private String language;

    public Checker() {}

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getProblemId() { return problemId; }
    public void setProblemId(int problemId) { this.problemId = problemId; }
    public String getCheckerCode() { return checkerCode; }
    public void setCheckerCode(String checkerCode) { this.checkerCode = checkerCode; }
    public String getCheckerType() { return checkerType; }
    public void setCheckerType(String checkerType) { this.checkerType = checkerType; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    @Override
    public String toString() {
        return checkerType + " (" + language + ")";
    }
}