import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class Note {

    private int id;
    private String title;
    private String content;
    private Folder folder;
    private List<Tag> tags = new ArrayList<>();
    private boolean pinned;
    private Timestamp updatedAt;

    public Note(int id, String title, String content, Folder folder, boolean pinned, Timestamp updatedAt) {
        this.id = id;
        this.title = title;
        this.content = content == null ? "" : content;
        this.folder = folder;
        this.pinned = pinned;
        this.updatedAt = updatedAt;
    }

    public void addTag(Tag tag) {
        tags.add(tag);
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public Folder getFolder() {
        return folder;
    }

    public List<Tag> getTags() {
        return tags;
    }

    public boolean isPinned() {
        return pinned;
    }

    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public int getFolderId() {
        return folder == null ? 0 : folder.getId();
    }

    public String getFolderName() {
        return folder == null ? "No folder" : folder.getName();
    }

    public String getUpdatedText() {
        return updatedAt.toString().substring(0, 16);
    }

    public String getTagText() {
        String text = "";
        for (Tag t : tags) {
            if (!text.isEmpty()) {
                text += ", ";
            }
            text += t.getName();
        }
        return text;
    }
}
