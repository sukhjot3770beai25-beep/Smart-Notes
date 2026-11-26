import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class Main {

    static NoteDAO noteDAO = new NoteDAO();
    static FolderDAO folderDAO = new FolderDAO();

    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/", Main::handle);
        server.start();
        System.out.println("Smart Notes is running at http://localhost:8080");

        try {
            java.awt.Desktop.getDesktop().browse(new java.net.URI("http://localhost:8080"));
        } catch (Exception e) {
            System.out.println("Could not open browser by itself - open http://localhost:8080 manually.");
        }
    }

    static void handle(HttpExchange ex) {
        try {
            String path = ex.getRequestURI().getPath();

            switch (path) {
                case "/":
                    Html.redirect(ex, "/dashboard");
                    break;
                case "/style.css":
                    Html.sendCss(ex);
                    break;
                case "/dashboard":
                    showDashboard(ex);
                    break;
                case "/new":
                    showEditor(ex, null);
                    break;
                case "/edit":
                    showEditor(ex, noteDAO.getNote(Html.getInt(Html.query(ex), "id")));
                    break;
                case "/save":
                    saveNote(ex);
                    break;
                case "/delete":
                    noteDAO.deleteNote(Html.getInt(Html.form(ex), "id"));
                    Html.redirect(ex, "/dashboard");
                    break;
                case "/pin":
                    noteDAO.togglePin(Html.getInt(Html.form(ex), "id"));
                    Html.redirect(ex, "/dashboard");
                    break;
                case "/folder/add":
                    addFolder(ex);
                    break;
                case "/folder/delete":
                    folderDAO.deleteFolder(Html.getInt(Html.form(ex), "id"));
                    Html.redirect(ex, "/dashboard");
                    break;
                default:
                    Html.send(ex, "<h2>Page not found</h2><a href='/dashboard'>Go back</a>");
            }
        } catch (Exception e) {
            e.printStackTrace();
            try {
                Html.send(ex, "<h2>Something went wrong</h2><p>" + Html.esc(e.toString()) + "</p><a href='/dashboard'>Go back</a>");
            } catch (Exception ignored) {
            }
        }
    }

    static void showDashboard(HttpExchange ex) throws Exception {
        Map<String, String> q = Html.query(ex);
        String keyword = Html.get(q, "q");
        int folderId = Html.getInt(q, "folder");
        String tag = Html.get(q, "tag");
        String sort = Html.get(q, "sort").equals("title") ? "title" : "date";

        List<Note> allNotes = noteDAO.getAllNotes();
        List<Folder> folders = folderDAO.getFolders();

        List<Note> notes = NoteManager.byFolder(allNotes, folderId);
        notes = NoteManager.byTag(notes, tag);
        notes = new ArrayList<>(NoteManager.search(notes, keyword));
        NoteManager.sort(notes, sort);

        String page = Html.readFile("dashboard.html")
            .replace("{{FOLDERS}}", folderList(folders, folderId, sort))
            .replace("{{TAGS}}", tagList(allNotes, tag, sort))
            .replace("{{RECENT}}", recentList(allNotes))
            .replace("{{FOLDER_ID}}", String.valueOf(folderId))
            .replace("{{TAG}}", Html.esc(tag))
            .replace("{{DATE_SELECTED}}", sort.equals("date") ? "selected" : "")
            .replace("{{TITLE_SELECTED}}", sort.equals("title") ? "selected" : "")
            .replace("{{HEADING}}", heading(folders, folderId, tag, keyword))
            .replace("{{SUGGESTIONS}}", suggestionList(allNotes, keyword, sort))
            .replace("{{NOTES}}", noteList(notes))
            .replace("{{SEARCH}}", Html.esc(keyword));
        Html.send(ex, page);
    }

    static String heading(List<Folder> folders, int folderId, String tag, String keyword) {
        if (!keyword.isEmpty()) return "Search results for \"" + Html.esc(keyword) + "\"";
        if (!tag.isEmpty()) return "Tag: #" + Html.esc(tag);

        for (Folder fo : folders) {
            if (fo.getId() == folderId) return "Folder: " + Html.esc(fo.getName());
        }
        return "All Notes";
    }

    static String folderList(List<Folder> folders, int folderId, String sort) {
        String html = "<li><a class='" + (folderId == 0 ? "active" : "") + "' href='/dashboard?sort=" + sort + "'>All Notes</a></li>";

        for (Folder fo : folders) {
            html += "<li>"
                + "<a class='" + (fo.getId() == folderId ? "active" : "") + "' href='/dashboard?folder=" + fo.getId() + "&sort=" + sort + "'>" + Html.esc(fo.getName()) + "</a>"
                + "<form method='post' action='/folder/delete'>"
                + "<input type='hidden' name='id' value='" + fo.getId() + "'>"
                + "<button class='x' title='Delete folder'>&times;</button></form>"
                + "</li>";
        }
        return html;
    }

    static String tagList(List<Note> allNotes, String tag, String sort) throws Exception {
        String html = "";
        for (String t : NoteManager.allTags(allNotes)) {
            html += "<a class='tag" + (t.equalsIgnoreCase(tag) ? " active" : "") + "' href='/dashboard?tag=" + Html.url(t) + "&sort=" + sort + "'>#" + Html.esc(t) + "</a> ";
        }
        return html.isEmpty() ? "<small>No tags yet</small>" : html;
    }

    static String recentList(List<Note> allNotes) {
        String html = "";
        for (Note n : NoteManager.recent(allNotes, 5)) {
            html += "<li><a href='/edit?id=" + n.getId() + "'>" + Html.esc(n.getTitle()) + "</a><small>" + n.getUpdatedText() + "</small></li>";
        }
        return html.isEmpty() ? "<li><small>No notes yet</small></li>" : html;
    }

    static String suggestionList(List<Note> allNotes, String keyword, String sort) throws Exception {
        String html = "";
        for (String word : NoteManager.suggestions(allNotes, keyword)) {
            html += "<a class='tag' href='/dashboard?q=" + Html.url(word) + "&sort=" + sort + "'>" + Html.esc(word) + "</a> ";
        }
        return html.isEmpty() ? "" : "<p class='suggest'>Related keywords: " + html + "</p>";
    }

    static String noteList(List<Note> notes) throws Exception {
        String pinned = "";
        String others = "";

        for (Note n : notes) {
            if (n.isPinned()) {
                pinned += noteCard(n);
            } else {
                others += noteCard(n);
            }
        }

        if (pinned.isEmpty() && others.isEmpty()) {
            return "<p class='empty'>No notes found. Click <b>+ New Note</b> to make one.</p>";
        }

        String html = "";
        if (!pinned.isEmpty()) html += "<h3 class='section'>&#128204; Pinned</h3><div class='grid'>" + pinned + "</div>";
        if (!others.isEmpty()) html += "<h3 class='section'>Notes</h3><div class='grid'>" + others + "</div>";
        return html;
    }

    static String noteCard(Note n) throws Exception {
        String preview = n.getContent();
        if (preview.length() > 150) preview = preview.substring(0, 150) + "...";

        String tags = "";
        for (Tag t : n.getTags()) {
            tags += "<a class='tag' href='/dashboard?tag=" + Html.url(t.getName()) + "'>#" + Html.esc(t.getName()) + "</a> ";
        }

        return "<div class='card" + (n.isPinned() ? " pinned" : "") + "'>"
            + "<h4>" + Html.esc(n.getTitle()) + "</h4>"
            + "<p class='meta'>" + Html.esc(n.getFolderName()) + " &middot; " + n.getUpdatedText() + "</p>"
            + "<p class='preview'>" + Html.esc(preview) + "</p>"
            + "<p>" + tags + "</p>"
            + "<div class='actions'>"
            + "<a class='btn small' href='/edit?id=" + n.getId() + "'>Edit</a>"
            + "<form method='post' action='/pin'><input type='hidden' name='id' value='" + n.getId() + "'>"
            + "<button class='btn small light'>" + (n.isPinned() ? "Unpin" : "Pin") + "</button></form>"
            + "<form method='post' action='/delete'><input type='hidden' name='id' value='" + n.getId() + "'>"
            + "<button class='btn small danger'>Delete</button></form>"
            + "</div></div>";
    }

    static void showEditor(HttpExchange ex, Note note) throws Exception {
        int selectedFolder = note == null ? 0 : note.getFolderId();

        String options = "<option value='0'>No folder</option>";
        for (Folder fo : folderDAO.getFolders()) {
            options += "<option value='" + fo.getId() + "'" + (fo.getId() == selectedFolder ? " selected" : "") + ">"
                + Html.esc(fo.getName()) + "</option>";
        }

        String page = Html.readFile("editor.html")
            .replace("{{PAGE_TITLE}}", note == null ? "New Note" : "Edit Note")
            .replace("{{ID}}", note == null ? "0" : String.valueOf(note.getId()))
            .replace("{{TITLE}}", note == null ? "" : Html.esc(note.getTitle()))
            .replace("{{TAGS}}", note == null ? "" : Html.esc(note.getTagText()))
            .replace("{{FOLDER_OPTIONS}}", options)
            .replace("{{CONTENT}}", note == null ? "" : Html.esc(note.getContent()));
        Html.send(ex, page);
    }

    static void saveNote(HttpExchange ex) throws Exception {
        Map<String, String> f = Html.form(ex);
        String title = Html.get(f, "title");
        if (title.isEmpty()) title = "Untitled";

        noteDAO.saveNote(Html.getInt(f, "id"), title, Html.get(f, "content"),
                Html.getInt(f, "folder"), Html.get(f, "tags"));
        Html.redirect(ex, "/dashboard");
    }

    static void addFolder(HttpExchange ex) throws Exception {
        String name = Html.get(Html.form(ex), "name");
        if (!name.isEmpty()) folderDAO.addFolder(name);
        Html.redirect(ex, "/dashboard");
    }
}
