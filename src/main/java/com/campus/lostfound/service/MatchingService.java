package com.campus.lostfound.service;

import com.campus.lostfound.dto.MatchResultDto;
import com.campus.lostfound.entity.*;
import com.campus.lostfound.repository.ItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class MatchingService {

    private static final Set<String> STOP_WORDS = Set.of(
            "the", "a", "an", "and", "or", "in", "on", "at", "near", "with", "for", "of", "to",
            "my", "i", "is", "was", "it", "this", "that", "item", "lost", "found", "campus", "please", "very"
    );

    private final ItemRepository itemRepository;
    private final NotificationService notificationService;

    public MatchingService(ItemRepository itemRepository, NotificationService notificationService) {
        this.itemRepository = itemRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<MatchResultDto> findMatchesForItem(Item sourceItem) {
        if (sourceItem == null || sourceItem.getApprovalStatus() != ApprovalStatus.APPROVED) {
            return List.of();
        }
        ItemType targetType = sourceItem.getItemType() == ItemType.LOST ? ItemType.FOUND : ItemType.LOST;
        List<Item> candidates = itemRepository.findByItemTypeAndApprovalStatusAndStatusNotOrderByCreatedAtDesc(
                targetType, ApprovalStatus.APPROVED, ItemStatus.RETURNED
        );

        List<MatchResultDto> results = new ArrayList<>();
        for (Item candidate : candidates) {
            if (candidate.getId().equals(sourceItem.getId())) continue;
            if (candidate.getStatus() == ItemStatus.CLAIMED) continue;

            MatchResultDto match = evaluateMatch(sourceItem, candidate);
            if (match != null && match.getMatchPercentage() >= 40) {
                results.add(match);
            }
        }

        results.sort(Comparator.comparingInt(MatchResultDto::getMatchPercentage).reversed());
        return results.stream().limit(6).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<MatchResultDto> findAllMatchesForStudent(User student) {
        List<Item> myLostItems = itemRepository.findByReporterAndItemTypeOrderByCreatedAtDesc(student, ItemType.LOST);
        List<MatchResultDto> allMatches = new ArrayList<>();
        for (Item lostItem : myLostItems) {
            if (lostItem.getStatus() == ItemStatus.RETURNED || lostItem.getApprovalStatus() != ApprovalStatus.APPROVED) {
                continue;
            }
            allMatches.addAll(findMatchesForItem(lostItem));
        }
        allMatches.sort(Comparator.comparingInt(MatchResultDto::getMatchPercentage).reversed());
        return allMatches;
    }

    @Transactional
    public void scanAndNotifyMatches(Item newlyReportedItem) {
        if (newlyReportedItem == null || newlyReportedItem.getApprovalStatus() != ApprovalStatus.APPROVED) {
            return;
        }
        List<MatchResultDto> matches = findMatchesForItem(newlyReportedItem);
        for (MatchResultDto match : matches) {
            if (match.getMatchPercentage() < 55) continue;

            Item candidate = match.getCandidateItem();
            if (candidate.getReporter().getId().equals(newlyReportedItem.getReporter().getId())) {
                continue;
            }

            if (newlyReportedItem.getItemType() == ItemType.FOUND && candidate.getItemType() == ItemType.LOST) {
                if (candidate.getStatus() == ItemStatus.LOST) {
                    candidate.setStatus(ItemStatus.POTENTIAL_MATCH);
                    itemRepository.save(candidate);
                }
                notificationService.notifyUser(
                        candidate.getReporter(),
                        "Potential Match Discovered (" + match.getMatchPercentage() + "%)",
                        "A newly reported found item '" + newlyReportedItem.getTitle() + "' (" + newlyReportedItem.getReportCode()
                                + ") may match your lost item '" + candidate.getTitle() + "'. Indicative score only — please inspect details.",
                        NotificationType.MATCH,
                        "/found-items/" + newlyReportedItem.getId()
                );
            } else if (newlyReportedItem.getItemType() == ItemType.LOST && candidate.getItemType() == ItemType.FOUND) {
                if (newlyReportedItem.getStatus() == ItemStatus.LOST) {
                    newlyReportedItem.setStatus(ItemStatus.POTENTIAL_MATCH);
                    itemRepository.save(newlyReportedItem);
                }
                notificationService.notifyUser(
                        newlyReportedItem.getReporter(),
                        "Potential Match Found (" + match.getMatchPercentage() + "%)",
                        "Your lost item '" + newlyReportedItem.getTitle() + "' closely matches found item '" + candidate.getTitle()
                                + "' (" + candidate.getReportCode() + "). Review and submit a claim if it belongs to you.",
                        NotificationType.MATCH,
                        "/found-items/" + candidate.getId()
                );
            }
        }
    }

    public MatchResultDto evaluateMatch(Item source, Item candidate) {
        List<String> reasons = new ArrayList<>();
        double score = 0.0;

        // 1. Category match (35 points)
        boolean sameCategory = source.getCategory() != null && candidate.getCategory() != null
                && Objects.equals(source.getCategory().getId(), candidate.getCategory().getId());
        if (sameCategory) {
            score += 35.0;
            reasons.add("Same Category: " + source.getCategory().getName());
        }

        // 2. Title similarity (30 points)
        Set<String> sourceTitleTokens = tokenize(source.getTitle());
        Set<String> candTitleTokens = tokenize(candidate.getTitle());
        double titleJaccard = jaccardSimilarity(sourceTitleTokens, candTitleTokens);
        double titleCharSim = normalizedContainmentOrSimilarity(
                safeLower(source.getTitle()), safeLower(candidate.getTitle()));
        double titleScore = Math.max(titleJaccard, titleCharSim * 0.9);
        if (titleScore > 0.15) {
            score += titleScore * 30.0;
            Set<String> sharedTitle = intersection(sourceTitleTokens, candTitleTokens);
            if (!sharedTitle.isEmpty()) {
                reasons.add("Name match: " + String.join(", ", sharedTitle));
            }
        }

        // 3. Description keyword overlap (20 points)
        Set<String> sourceDescTokens = tokenize(source.getTitle() + " " + source.getDescription() + " " + safeStr(source.getIdentifyingInfo()));
        Set<String> candDescTokens = tokenize(candidate.getTitle() + " " + candidate.getDescription() + " " + safeStr(candidate.getIdentifyingInfo()));
        Set<String> sharedKeywords = intersection(sourceDescTokens, candDescTokens);
        double descRatio = sourceDescTokens.isEmpty() || candDescTokens.isEmpty() ? 0.0
                : (double) sharedKeywords.size() / Math.min(sourceDescTokens.size(), candDescTokens.size());
        descRatio = Math.min(1.0, descRatio);
        if (descRatio > 0.1) {
            score += descRatio * 20.0;
            if (!sharedKeywords.isEmpty()) {
                String topKeywords = sharedKeywords.stream().limit(4).collect(Collectors.joining(", "));
                reasons.add("Shared attributes: " + topKeywords);
            }
        }

        // 4. Location similarity (10 points)
        Set<String> sourceLocTokens = tokenize(source.getLocation());
        Set<String> candLocTokens = tokenize(candidate.getLocation());
        double locSim = jaccardSimilarity(sourceLocTokens, candLocTokens);
        if (locSim > 0 || safeLower(source.getLocation()).contains(safeLower(candidate.getLocation()))
                || safeLower(candidate.getLocation()).contains(safeLower(source.getLocation()))) {
            double locPoints = Math.max(locSim, 0.65) * 10.0;
            score += locPoints;
            reasons.add("Campus area proximity: " + candidate.getLocation());
        }

        // 5. Date proximity (5 points)
        if (source.getItemDate() != null && candidate.getItemDate() != null) {
            long daysDiff = Math.abs(ChronoUnit.DAYS.between(source.getItemDate(), candidate.getItemDate()));
            if (daysDiff <= 14) {
                double dateFactor = Math.max(0.0, 1.0 - (daysDiff / 15.0));
                score += dateFactor * 5.0;
                if (daysDiff <= 3) {
                    reasons.add(daysDiff == 0 ? "Reported on the same day" : "Reported within " + daysDiff + " day(s)");
                }
            }
        }

        // Avoid weak cross-category noise unless strong text overlap exists
        if (!sameCategory && score < 48.0) {
            return null;
        }

        int finalPercentage = (int) Math.min(98, Math.round(score));
        if (finalPercentage < 40 || reasons.isEmpty()) {
            return null;
        }
        return new MatchResultDto(source, candidate, finalPercentage, reasons);
    }

    private Set<String> tokenize(String text) {
        if (text == null || text.isBlank()) return Set.of();
        String cleaned = text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\s]", " ");
        Set<String> tokens = new LinkedHashSet<>();
        for (String word : cleaned.split("\\s+")) {
            if (word.length() >= 2 && !STOP_WORDS.contains(word)) {
                tokens.add(word);
            }
        }
        return tokens;
    }

    private double jaccardSimilarity(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) return 0.0;
        Set<String> inter = intersection(a, b);
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        return (double) inter.size() / union.size();
    }

    private Set<String> intersection(Set<String> a, Set<String> b) {
        Set<String> result = new LinkedHashSet<>(a);
        result.retainAll(b);
        return result;
    }

    private double normalizedContainmentOrSimilarity(String a, String b) {
        if (a.isEmpty() || b.isEmpty()) return 0.0;
        if (a.equals(b)) return 1.0;
        if (a.contains(b) || b.contains(a)) return 0.85;
        int dist = levenshtein(a, b);
        int maxLen = Math.max(a.length(), b.length());
        return Math.max(0.0, 1.0 - ((double) dist / maxLen));
    }

    private int levenshtein(String s1, String s2) {
        int[] prev = new int[s2.length() + 1];
        for (int j = 0; j <= s2.length(); j++) prev[j] = j;
        for (int i = 1; i <= s1.length(); i++) {
            int[] curr = new int[s2.length() + 1];
            curr[0] = i;
            for (int j = 1; j <= s2.length(); j++) {
                int cost = s1.charAt(i - 1) == s2.charAt(j - 1) ? 0 : 1;
                curr[j] = Math.min(Math.min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            prev = curr;
        }
        return prev[s2.length()];
    }

    private String safeLower(String val) {
        return val == null ? "" : val.trim().toLowerCase(Locale.ROOT);
    }

    private String safeStr(String val) {
        return val == null ? "" : val;
    }
}
