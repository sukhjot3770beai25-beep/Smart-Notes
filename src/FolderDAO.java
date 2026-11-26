import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class FolderDAO {

    public List<Folder> getFolders() throws Exception {
        List<Folder> list = new ArrayList<>();
        try (Connection con = DB.getConnection()) {
            PreparedStatement ps = con.prepareStatement("SELECT id, name FROM folders ORDER BY name");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Folder(rs.getInt("id"), rs.getString("name")));
            }
        }
        return list;
    }

    public void addFolder(String name) throws Exception {
        try (Connection con = DB.getConnection()) {
            PreparedStatement ps = con.prepareStatement("INSERT INTO folders (name) VALUES (?)");
            ps.setString(1, name);
            ps.executeUpdate();
        }
    }

    public void deleteFolder(int folderId) throws Exception {
        try (Connection con = DB.getConnection()) {
            PreparedStatement ps = con.prepareStatement("DELETE FROM folders WHERE id = ?");
            ps.setInt(1, folderId);
            ps.executeUpdate();
        }
    }
}
