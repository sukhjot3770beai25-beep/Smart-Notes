import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

public class NoteManager {

    private static final HashSet<String> STOP_WORDS = new HashSet<>(Arrays.asList(
        "the", "and", "for", "with", "this", "that", "are", "was", "from", "you", "your",
        "has", "have", "not", "but", "can", "will", "all", "its", "into", "about", "what"));

    public static List<Note> search(List<Note> notes, String keyword) {
        if (keyword.isEmpty()) return notes;

        String key = keyword.toLowerCase();
        List<Note> result = new ArrayList<>();
        for (Note n : notes) {
            if (matches(n, key)) result.add(n);
        }
        return result;
    }

    private static boolean matches(Note n, String key) {
        if (n.getTitle().toLowerCase().contains(key)) return true;
        if (n.getContent().toLowerCase().contains(key)) return true;

        for (Tag t : n.getTags()) {
            if (t.getName().toLowerCase().contains(key)) return true;
        }
        return false;
    }

    public static List<Note> byFolder(List<Note> notes, int folderId) {
        if (folderId == 0) return notes;

        List<Note> result = new ArrayList<>();
        for (Note n : notes) {
            if (n.getFolderId() == folderId) result.add(n);
        }
        return result;
    }

    public static List<Note> byTag(List<Note> notes, String tag) {
        if (tag.isEmpty()) return notes;

        List<Note> result = new ArrayList<>();
        for (Note n : notes) {
            for (Tag t : n.getTags()) {
                if (t.getName().equalsIgnoreCase(tag)) {
                    result.add(n);
                    break;
                }
            }
        }
        return result;
    }

    public static void sort(List<Note> notes, String sortBy) {
        if (sortBy.equals("title")) {
            notes.sort((a, b) -> a.getTitle().compareToIgnoreCase(b.getTitle()));
        } else {
            notes.sort((a, b) -> b.getUpdatedAt().compareTo(a.getUpdatedAt()));
        }
        notes.sort((a, b) -> Boolean.compare(b.isPinned(), a.isPinned()));
    }

    public static List<Note> recent(List<Note> notes, int count) {
        List<Note> copy = new ArrayList<>(notes);
        copy.sort((a, b) -> b.getUpdatedAt().compareTo(a.getUpdatedAt()));
        return copy.subList(0, Math.min(count, copy.size()));
    }

    public static List<String> allTags(List<Note> notes) {
        HashSet<Tag> set = new HashSet<>();
        for (Note n : notes) {
            set.addAll(n.getTags());
        }

        List<String> list = new ArrayList<>();
        for (Tag t : set) list.add(t.getName());
        list.sort(String::compareToIgnoreCase);
        return list;
    }

    public static List<String> suggestions(List<Note> notes, String keyword) {
        List<String> result = new ArrayList<>();
        if (keyword.isEmpty()) return result;

        String key = keyword.toLowerCase();
        HashMap<String, Integer> score = new HashMap<>();

        for (Note n : search(notes, keyword)) {
            for (Tag t : n.getTags()) {
                addPoints(score, t.getName().toLowerCase(), 2, key);
            }

            String text = n.getTitle() + " " + n.getContent();
            for (String word : text.toLowerCase().split("[^a-z0-9]+")) {
                addPoints(score, word, 1, key);
            }
        }

        List<Map.Entry<String, Integer>> entries = new ArrayList<>(score.entrySet());
        entries.sort((a, b) -> b.getValue() - a.getValue());
        for (int i = 0; i < entries.size() && i < 5; i++) {
            result.add(entries.get(i).getKey());
        }
        return result;
    }

    private static void addPoints(HashMap<String, Integer> score, String word, int points, String key) {
        if (word.length() < 3) return;
        if (word.contains(key)) return;
        if (STOP_WORDS.contains(word)) return;

        score.put(word, score.getOrDefault(word, 0) + points);
    }
}
