public class Tag {

    private int id;
    private String name;

    public Tag(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Tag && ((Tag) other).name.equalsIgnoreCase(this.name);
    }

    @Override
    public int hashCode() {
        return name.toLowerCase().hashCode();
    }
}
