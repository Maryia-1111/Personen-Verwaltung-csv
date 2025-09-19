package at.personalverwaltung.model;

public class PersonManagement {

    private int id;
    private String title;
    private int[] personIds;

    public PersonManagement() {
    }

    public PersonManagement(int id, String title, int[] personIds) {
        this.id = id;
        this.title = title;
        this.personIds = personIds;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public int[] getPersonIds() {
        return personIds;
    }

    public void setPersonIds(int[] personIds) {
        this.personIds = personIds;
    }

    @Override
    public String toString() {
        String ids = "";
        if (personIds != null) {
            for (int i = 0; i < personIds.length; i++) {
                if (i > 0)
                    ids += ",";
                ids += personIds[i];
            }
        }
        return "PersonManagement{id=" + id + ", title='" + title + "', personIds=[" + ids + "]}";
    }
}