package src.model;

import java.io.File;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class DocumentData {

    private final File file;
    private final Set<String> words;

    public DocumentData(File file, String content) {
        this.file = file;
        this.words = extractWords(content);
    }

    private Set<String> extractWords(String content) {

        Set<String> result = new HashSet<>();

        if (content == null || content.trim().isEmpty()) {
            return result;
        }

        String normalized = content
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", " ")
                .trim();

        if (!normalized.isEmpty()) {
            String[] tokens = normalized.split("\\s+");

            for (String token : tokens) {
                if (!token.isEmpty()) {
                    result.add(token);
                }
            }
        }

        return result;
    }

    public File getFile() {
        return file;
    }

    public Set<String> getWords() {
        return words;
    }

    public static double calculateSimilarity(
            Set<String> first,
            Set<String> second) {

        if (first.isEmpty() && second.isEmpty()) {
            return 0.0;
        }

        Set<String> intersection = new HashSet<>(first);
        intersection.retainAll(second);

        Set<String> union = new HashSet<>(first);
        union.addAll(second);

        return (double) intersection.size() / union.size() * 100.0;
    }
}

