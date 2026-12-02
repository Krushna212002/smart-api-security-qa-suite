package com.claimguard.qa.models;

public class ClaimDecisionRequest {
    private String decision;
    private String reviewerNotes;

    public ClaimDecisionRequest() {
    }

    public ClaimDecisionRequest(String decision, String reviewerNotes) {
        this.decision = decision;
        this.reviewerNotes = reviewerNotes;
    }

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public String getReviewerNotes() {
        return reviewerNotes;
    }

    public void setReviewerNotes(String reviewerNotes) {
        this.reviewerNotes = reviewerNotes;
    }
}
