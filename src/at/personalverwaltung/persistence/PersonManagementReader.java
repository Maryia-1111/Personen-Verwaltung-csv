package at.personalverwaltung.persistence;

import at.personalverwaltung.model.PersonManagement;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

public class PersonManagementReader {

    private final Path filePath;

    public PersonManagementReader(Path filePath) {
        this.filePath = filePath;
    }

    // auslesen
    public ArrayList<PersonManagement> readAll() {
        ArrayList<PersonManagement> list = new ArrayList<PersonManagement>();
        if (!Files.exists(filePath))
            return list;

        try (BufferedReader br = Files.newBufferedReader(filePath)) {
            String header = br.readLine(); // Header lesen
            if (header == null)
                return list;

            String line;
            while ((line = br.readLine()) != null) { // Datensätze lesen
                if (!line.trim().isEmpty()) {
                    String[] p = line.split(";", -1); // fester Trenner ';'
                    if (p.length >= 2) {
                        int id = parseIntSafe(unquote(p[0]));
                        String name = unquote(p[1]);
                        list.add(new PersonManagement(id, name, new int[0]));
                    }
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Fehler beim Lesen von personenManagements.csv", e);
        }
        return list;
    }

    // kleine Utils
    private int parseIntSafe(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private String unquote(String s) {
        if (s == null)
            return "";
        String t = s.trim();
        if (t.startsWith("\"") && t.endsWith("\"") && t.length() >= 2) {
            return t.substring(1, t.length() - 1);
        }
        return t;
    }
}