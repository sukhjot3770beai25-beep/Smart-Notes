# Smart Notes – Personal Knowledge Base

A note-taking web app: create, edit, delete and organize notes with **folders**, **tags** and **keywords**.
Search titles/content, pin important notes, see recently updated notes, and get **related-keyword suggestions**.

**Tech:** HTML5 + CSS3 (frontend) · Core Java (backend) · JDBC · MySQL

---

## 1. Folder structure

```
JAVA_PROJECT/
├── database.sql         ← creates database + 4 tables (run once)
├── .vscode/             ← VS Code settings (uses jars in lib, runs Main)
├── lib/                 ← put mysql-connector-j-x.x.x.jar here
├── src/                 ← Java backend
│   ├── Main.java        ← starts web server, decides which URL does what
│   ├── DB.java          ← connects to MySQL (change password here)
│   ├── Note.java        ← model: one note  (HAS a Folder + many Tags)
│   ├── Folder.java      ← model: one folder
│   ├── Tag.java         ← model: one tag
│   ├── NoteDAO.java     ← SQL: load/save notes + tags (many-to-many)
│   ├── FolderDAO.java   ← SQL: add/delete/list folders
│   ├── NoteManager.java ← pure Java: search, filter, sort, recent, suggestions
│   └── Html.java        ← helpers: read forms, send pages
└── web/                 ← Frontend
    ├── dashboard.html
    ├── editor.html
    └── style.css
```

---

## 2. How to run (Windows + VS Code)

1. **Install** JDK 17+, VS Code + *Extension Pack for Java*, and **MySQL** (MySQL Installer → Server + Workbench).
2. **Create the database:** MySQL Workbench → File → Open SQL Script → `database.sql` → ⚡ run.
3. **Get the driver:** https://dev.mysql.com/downloads/connector/j/ → *Platform Independent* → ZIP →
   copy `mysql-connector-j-x.x.x.jar` into `lib`.
4. **Set your password:** `src/DB.java` → change `USER` / `PASSWORD`.
5. **VS Code:** File → Open Folder → `JAVA_PROJECT`. Run & Debug (Ctrl+Shift+D) → **Run Smart Notes** → ▶.
6. Open **http://localhost:8080**

---

## 3. How it works (caveman version)

```
 Browser ──click/form──► Main.java (looks at URL)
                            │
                            ├─► NoteDAO / FolderDAO ──JDBC──► MySQL   (load + save only)
                            │        returns List<Note> (each Note has Folder + Tags inside)
                            │
                            ├─► NoteManager (Java)  search / filter / sort / recent / suggestions
                            │
                            └─► fills HTML template ({{NOTES}} etc.) and sends page back
 Browser ◄──── HTML page ───┘
```

- Java has a **built-in web server** (`com.sun.net.httpserver.HttpServer`) – no Tomcat.
- HTML files have blanks like `{{NOTES}}`; Java fills them with `.replace()`.
- **Database = storage. Java = brain.** MySQL only saves and loads. All searching,
  sorting and suggestions happen in Java (`NoteManager`).

### URLs

| URL | What happens |
|---|---|
| `/dashboard` | folders, tags, recent notes, pinned notes, all notes |
| `/dashboard?q=java` | keyword search (title, content, tags) + related keywords |
| `/dashboard?folder=2` / `?tag=exam` | filter by folder / tag |
| `/dashboard?sort=title` | sort A–Z (default = newest first) |
| `/new`, `/edit?id=5` | note editor |
| `/save` | save note (id 0 = new, else update) |
| `/delete`, `/pin` | delete note / pin-unpin |
| `/folder/add`, `/folder/delete` | add / remove folder |

---

## 4. Feature → code

| Feature | Where |
|---|---|
| Create / edit note | `NoteDAO.saveNote()` |
| Delete note | `NoteDAO.deleteNote()` |
| Folders | `FolderDAO` |
| Tags (many-to-many) | `NoteDAO.saveTags()` + `getOrCreateTag()` → tables `tags` + `note_tags` |
| Keyword search | `NoteManager.search()` → `toLowerCase().contains()` on title, content, tags |
| Pinned notes | `NoteDAO.togglePin()`; pinned shown on top in `NoteManager.sort()` |
| Recent notes | `NoteManager.recent()` → newest 5 by `updatedAt` |
| Sort by date / title | `NoteManager.sort()` with Comparators |
| Related-keyword suggestions | `NoteManager.suggestions()` → HashMap word scores |

---

## 5. Syllabus points → where they are

| Requirement | Where in code |
|---|---|
| **Note, Folder, Tag classes** | `Note.java`, `Folder.java`, `Tag.java` |
| **Composition** | `Note` has a `Folder folder` and `List<Tag> tags` inside it (HAS-A). A Note is built from these objects. (Strictly this is *aggregation* – a Folder can exist without the Note. Good point to mention if asked.) |
| **HashMap** | `NoteDAO.getAllNotes()` → `HashMap<Integer, Note>` to attach tags to the right note fast. `NoteManager.suggestions()` → `HashMap<String, Integer>` word → score. |
| **HashSet** | `NoteDAO.saveTags()` removes duplicate tag names ("java, java" → one). `NoteManager.allTags()` puts Tag objects in a `HashSet<Tag>` so each tag shows once in the sidebar – this works because `Tag` overrides `equals()` and `hashCode()`. `STOP_WORDS` = set of ignored words. |
| **String searching** | `NoteManager.matches()` → `toLowerCase()` + `contains()`. Suggestions use `split("[^a-z0-9]+")` to cut text into words. |
| **Sorting by date / title** | `NoteManager.sort()` → `notes.sort((a,b) -> ...)` with Comparator lambdas. |
| **JDBC storage** | `DB.java`, `NoteDAO.java`, `FolderDAO.java` with `PreparedStatement`. |
| **Many-to-many tag mapping** | table `note_tags (note_id, tag_id)` in `database.sql`. |

### Other OOP points
- **Encapsulation** – all fields `private`, read through getters.
- **Constructors** – objects are filled in one go: `new Note(id, title, content, folder, pinned, time)`.
- **Static methods** – `NoteManager`, `Html`, `DB.getConnection()` need no object.
- **Overriding** – `Tag` overrides `equals()` and `hashCode()` from `Object` (used by `HashSet<Tag>` in `NoteManager.allTags()`).
- **Exception handling** – `try/catch` in `Main.handle()` so one error doesn't crash the server.
- **Separation of work** – models hold data, DAOs talk to DB, NoteManager does logic, Main shows pages.
  Inside `Main`, each part of the dashboard has its own small method: `heading()`, `folderList()`,
  `tagList()`, `recentList()`, `suggestionList()`, `noteList()`, `noteCard()`.

---

## 6. Database design (4 tables)

```
folders (id, name)
notes   (id, title, content, folder_id → folders, pinned, created_at, updated_at)
tags    (id, name UNIQUE)
note_tags (note_id → notes, tag_id → tags)   PRIMARY KEY (note_id, tag_id)
```

- One folder → many notes (**one-to-many**, `notes.folder_id`).
- Notes ↔ tags (**many-to-many**, through `note_tags`).
- `updated_at` updates by itself on edit (`ON UPDATE CURRENT_TIMESTAMP`).
- Delete folder → notes stay (`ON DELETE SET NULL`). Delete note → its tag links go (`ON DELETE CASCADE`).

## 7. JDBC steps (every DAO method)

1. Load driver – `Class.forName("com.mysql.cj.jdbc.Driver")`
2. Connect – `DriverManager.getConnection(url, user, password)`
3. Prepare – `con.prepareStatement("... WHERE id = ?")`
4. Fill `?` – `ps.setInt(1, id)`
5. Run – `executeQuery()` (SELECT) / `executeUpdate()` (INSERT, UPDATE, DELETE)
6. Read – `while (rs.next()) { rs.getString("title") }`
7. Close – `try (Connection con = ...)` closes automatically

## 8. How suggestions work (explain like this)

Search "exam" → take every note that matches → chop their title + content into words →
give each **tag 2 points**, each **word 1 point** → skip short words, boring words (`the`, `and`…)
and the searched word itself → show the **top 5**. Click one to search it.

## 9. Common viva questions

- **Why a separate `note_tags` table?** One note has many tags and one tag is on many notes. You can't
  store that in one column cleanly, so a link table holds pairs (note_id, tag_id).
- **Why PreparedStatement?** `?` values are sent separately, so input like `' OR 1=1 --` can't break the SQL
  (**SQL injection** safe).
- **Why search in Java and not SQL LIKE?** Project asks for Java string matching; also lets us search tags
  and build suggestions in the same place.
- **Why override equals/hashCode in Tag?** So `HashSet<Tag>` treats two `Tag("java")` objects as one. Without it, Java compares memory addresses and every tag object looks different.
- **Why `updated_at = updated_at` in pin?** Pinning is not editing, so it shouldn't change "Recently Updated".
- **Why `Html.esc()`?** If a note contains `<script>`, it shows as text, not run (stops XSS).
- **What is DAO?** Data Access Object – class whose only job is talking to the database.
