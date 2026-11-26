import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

public class NoteDAO {

    public List<Note> getAllNotes() throws Exception {
        List<Note> list = new ArrayList<>();
        HashMap<Integer, Note> noteById = new HashMap<>();

        try (Connection con = DB.getConnection()) {
            PreparedStatement ps = con.prepareStatement(
                "SELECT n.id, n.title, n.content, n.pinned, n.updated_at, f.id AS folder_id, f.name AS folder_name " +
                "FROM notes n LEFT JOIN folders f ON n.folder_id = f.id");
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                Folder folder = null;
                if (rs.getString("folder_name") != null) {
                    folder = new Folder(rs.getInt("folder_id"), rs.getString("folder_name"));
                }

                Note note = new Note(rs.getInt("id"), rs.getString("title"), rs.getString("content"),
                        folder, rs.getBoolean("pinned"), rs.getTimestamp("updated_at"));
                list.add(note);
                noteById.put(note.getId(), note);
            }

            PreparedStatement ps2 = con.prepareStatement(
                "SELECT nt.note_id, t.id, t.name FROM note_tags nt JOIN tags t ON nt.tag_id = t.id ORDER BY t.name");
            ResultSet rs2 = ps2.executeQuery();

            while (rs2.next()) {
                Note note = noteById.get(rs2.getInt("note_id"));
                note.addTag(new Tag(rs2.getInt("id"), rs2.getString("name")));
            }
        }
        return list;
    }

    public Note getNote(int id) throws Exception {
        for (Note n : getAllNotes()) {
            if (n.getId() == id) return n;
        }
        return null;
    }

    public void saveNote(int id, String title, String content, int folderId, String tagText) throws Exception {
        try (Connection con = DB.getConnection()) {
            if (id == 0) {
                PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO notes (title, content, folder_id) VALUES (?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
                ps.setString(1, title);
                ps.setString(2, content);
                setFolder(ps, 3, folderId);
                ps.executeUpdate();

                ResultSet keys = ps.getGeneratedKeys();
                keys.next();
                id = keys.getInt(1);
            } else {
                PreparedStatement ps = con.prepareStatement(
                    "UPDATE notes SET title = ?, content = ?, folder_id = ? WHERE id = ?");
                ps.setString(1, title);
                ps.setString(2, content);
                setFolder(ps, 3, folderId);
                ps.setInt(4, id);
                ps.executeUpdate();
            }

            saveTags(con, id, tagText);
        }
    }

    public void deleteNote(int id) throws Exception {
        try (Connection con = DB.getConnection()) {
            PreparedStatement ps = con.prepareStatement("DELETE FROM notes WHERE id = ?");
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public void togglePin(int id) throws Exception {
        try (Connection con = DB.getConnection()) {
            PreparedStatement ps = con.prepareStatement(
                "UPDATE notes SET pinned = NOT pinned, updated_at = updated_at WHERE id = ?");
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private void saveTags(Connection con, int noteId, String tagText) throws Exception {
        PreparedStatement clear = con.prepareStatement("DELETE FROM note_tags WHERE note_id = ?");
        clear.setInt(1, noteId);
        clear.executeUpdate();

        HashSet<String> names = new HashSet<>();
        for (String part : tagText.split(",")) {
            String name = part.trim().toLowerCase();
            if (!name.isEmpty()) names.add(name);
        }

        for (String name : names) {
            int tagId = getOrCreateTag(con, name);
            PreparedStatement link = con.prepareStatement("INSERT INTO note_tags (note_id, tag_id) VALUES (?, ?)");
            link.setInt(1, noteId);
            link.setInt(2, tagId);
            link.executeUpdate();
        }
    }

    private int getOrCreateTag(Connection con, String name) throws Exception {
        PreparedStatement find = con.prepareStatement("SELECT id FROM tags WHERE name = ?");
        find.setString(1, name);
        ResultSet rs = find.executeQuery();
        if (rs.next()) return rs.getInt("id");

        PreparedStatement add = con.prepareStatement("INSERT INTO tags (name) VALUES (?)", Statement.RETURN_GENERATED_KEYS);
        add.setString(1, name);
        add.executeUpdate();

        ResultSet keys = add.getGeneratedKeys();
        keys.next();
        return keys.getInt(1);
    }

    private void setFolder(PreparedStatement ps, int index, int folderId) throws Exception {
        if (folderId > 0) {
            ps.setInt(index, folderId);
        } else {
            ps.setNull(index, Types.INTEGER);
        }
    }
}
