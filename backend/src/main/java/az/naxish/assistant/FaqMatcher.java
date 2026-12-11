package az.naxish.assistant;

import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
public class FaqMatcher {

    private static final Set<String> STOPWORDS = Set.of(
            "what", "whats", "is", "are", "how", "do", "does", "did", "i", "my", "me", "can", "could", "the", "a", "an", "to", "of",
            "for", "in", "on", "with", "it", "you", "your", "there", "this", "that", "please", "about", "be", "am", "and", "or",
            "nece", "ne", "nedir", "bu", "bir", "ve", "ya", "men", "menim", "mene", "harada", "hara", "niye", "olar", "edim", "ucun",
            "ile", "da", "de", "hansi", "hansilar", "kim", "ki", "mi", "mu", "zehmet", "olmasa");

    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String lower = text.toLowerCase(Locale.ROOT).replace('ə', 'e').replace('ı', 'i');
        String stripped = Normalizer.normalize(lower, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return stripped.replaceAll("[^a-z0-9]+", " ").trim();
    }

    public static List<String> tokens(String normalized) {
        return Arrays.stream(normalized.split(" ")).filter(token -> !token.isBlank() && !STOPWORDS.contains(token)).toList();
    }

    public List<Match> rank(String question, List<FaqEntry> entries) {
        String query = normalize(question);
        List<String> queryTokens = tokens(query);
        if (query.isBlank()) {
            return List.of();
        }
        Map<String, Integer> documentFrequency = new HashMap<>();
        Map<FaqEntry, List<List<String>>> variantTokens = new HashMap<>();
        for (FaqEntry entry : entries) {
            Set<String> seen = new HashSet<>();
            List<List<String>> variants = new ArrayList<>();
            for (List<String> language : entry.questions().values()) {
                for (String variant : language) {
                    List<String> tokens = tokens(normalize(variant));
                    variants.add(tokens);
                    seen.addAll(tokens);
                }
            }
            seen.forEach(token -> documentFrequency.merge(token, 1, Integer::sum));
            variantTokens.put(entry, variants);
        }
        int documents = Math.max(1, entries.size());
        List<Match> matches = new ArrayList<>();
        for (FaqEntry entry : entries) {
            double best = 0;
            for (List<String> language : entry.questions().values()) {
                for (String variant : language) {
                    String normalizedVariant = normalize(variant);
                    double tokenScore = tokenScore(queryTokens, tokens(normalizedVariant), documentFrequency, documents);
                    double shapeScore = trigramDice(query, normalizedVariant);
                    best = Math.max(best, 0.7 * tokenScore + 0.3 * shapeScore);
                }
            }
            matches.add(new Match(entry, best));
        }
        matches.sort(Comparator.comparingDouble(Match::score).reversed());
        return matches;
    }

    private static double tokenScore(List<String> query, List<String> variant, Map<String, Integer> documentFrequency, int documents) {
        if (query.isEmpty() || variant.isEmpty()) {
            return 0;
        }
        double queryWeight = 0;
        double queryHit = 0;
        for (String token : query) {
            double weight = idf(token, documentFrequency, documents);
            queryWeight += weight;
            queryHit += weight * bestSimilarity(token, variant);
        }
        double variantWeight = 0;
        double variantHit = 0;
        for (String token : variant) {
            double weight = idf(token, documentFrequency, documents);
            variantWeight += weight;
            variantHit += weight * bestSimilarity(token, query);
        }
        double recall = queryWeight == 0 ? 0 : queryHit / queryWeight;
        double precision = variantWeight == 0 ? 0 : variantHit / variantWeight;
        return recall + precision == 0 ? 0 : 2 * recall * precision / (recall + precision);
    }

    private static double idf(String token, Map<String, Integer> documentFrequency, int documents) {
        int frequency = documentFrequency.entrySet().stream()
                .filter(entry -> similarity(token, entry.getKey()) >= 0.8)
                .mapToInt(Map.Entry::getValue)
                .max()
                .orElse(0);
        return Math.log(1 + (documents + 1.0) / (frequency + 1.0));
    }

    private static double bestSimilarity(String token, List<String> candidates) {
        double best = 0;
        for (String candidate : candidates) {
            best = Math.max(best, similarity(token, candidate));
        }
        return best;
    }

    static double similarity(String left, String right) {
        if (left.equals(right)) {
            return 1;
        }
        int shorter = Math.min(left.length(), right.length());
        if (shorter >= 3 && (left.startsWith(right) || right.startsWith(left))) {
            return 0.9;
        }
        int common = 0;
        while (common < shorter && left.charAt(common) == right.charAt(common)) {
            common++;
        }
        if (common >= 4) {
            return 0.8;
        }
        if (shorter >= 4) {
            double dice = trigramDice(left, right);
            return dice >= 0.5 ? dice * 0.8 : 0;
        }
        return 0;
    }

    static double trigramDice(String left, String right) {
        Set<String> a = trigrams(left);
        Set<String> b = trigrams(right);
        if (a.isEmpty() || b.isEmpty()) {
            return 0;
        }
        int shared = 0;
        for (String gram : a) {
            if (b.contains(gram)) {
                shared++;
            }
        }
        return 2.0 * shared / (a.size() + b.size());
    }

    private static Set<String> trigrams(String text) {
        String padded = "  " + text + " ";
        Set<String> grams = new HashSet<>();
        for (int index = 0; index + 3 <= padded.length(); index++) {
            grams.add(padded.substring(index, index + 3));
        }
        return grams;
    }

    public record Match(FaqEntry entry, double score) {
    }
}
