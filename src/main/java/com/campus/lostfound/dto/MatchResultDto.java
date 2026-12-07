package com.campus.lostfound.dto;

import com.campus.lostfound.entity.Item;

import java.util.List;

public class MatchResultDto {

    private final Item sourceItem;
    private final Item candidateItem;
    private final int matchPercentage;
    private final List<String> matchReasons;

    public MatchResultDto(Item sourceItem, Item candidateItem, int matchPercentage, List<String> matchReasons) {
        this.sourceItem = sourceItem;
        this.candidateItem = candidateItem;
        this.matchPercentage = matchPercentage;
        this.matchReasons = matchReasons;
    }

    public Item getSourceItem() { return sourceItem; }
    public Item getCandidateItem() { return candidateItem; }
    public int getMatchPercentage() { return matchPercentage; }
    public List<String> getMatchReasons() { return matchReasons; }

    public String getConfidenceLabel() {
        if (matchPercentage >= 80) return "High Indicative Match";
        if (matchPercentage >= 60) return "Strong Potential Match";
        return "Possible Match";
    }

    public String getBadgeClass() {
        if (matchPercentage >= 80) return "badge-match-high";
        if (matchPercentage >= 60) return "badge-match-med";
        return "badge-match-low";
    }
}
