package at.personalverwaltung.persistence;

import at.personalverwaltung.model.Address;
import at.personalverwaltung.model.Person;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

public class PersonReader {

    private final Path filePath;
    private final AddressReader addressReader;

    public PersonReader(Path filePath, AddressReader addressReader) { // Konstruktor
        this.filePath = filePath;
        this.addressReader = addressReader;
    }

    // CRUD
    // Create
    public int create(Person person, int pmId, String birthDateStr) {
        ArrayList<String[]> rows = readAllRaw();

        int maxId = 0; // max. Id finden
        for (int i = 1; i < rows.size(); i++) {
            String[] r = rows.get(i);
            String idStr = (r != null && r.length > 0) ? unquote(r[0]) : "";
            if (!idStr.isEmpty()) {
                int id = parseIntSafe(idStr);
                if (id > maxId) {
                    maxId = id;
                }
            }
        }

        int newId = maxId + 1;
        person.setId(newId);

        int addressId = ensureAddressExists(person.getAddress()); // Adresse prüfen/erstellen

        String dateForCsv = birthDateStr; // Fallback: falls Datum leer, dann "01.01.<Jahr>"
        boolean dateMissing = (dateForCsv == null || dateForCsv.trim().isEmpty());
        if (dateMissing) {
            dateForCsv = unquote(yearToDate(person.getBirthYear()));
        }

        ArrayList<String[]> updated = new ArrayList<String[]>(); // vorhandene Daten übernehmen
        for (int i = 0; i < rows.size(); i++) {
            updated.add(rows.get(i));
        }
        updated.add(new String[] {
                String.valueOf(newId),
                quote(safe(person.getFirstName())),
                quote(safe(person.getLastName())),
                quote(dateForCsv),
                quote(String.valueOf(addressId)),
                quote(safe(person.getGender())),
                quote(String.valueOf(pmId))
        });

        writeAllRaw(updated);
        return newId;
    }

    // read
    public Person get(int personId) {
        ArrayList<String[]> rows = readAllRaw();
        for (int i = 1; i < rows.size(); i++) { // Header überspringen
            String[] r = rows.get(i);
            boolean rowOk = (r != null && r.length >= 5 && isNumeric(unquote(r[0])));
            if (!rowOk)
                continue;

            int id = parseIntSafe(unquote(r[0]));
            if (id == personId) {
                int addrId = parseIntSafe(unquote(r[4]));
                Address addr = null;
                if (addrId > 0) {
                    try {
                        addr = addressReader.get(addrId);
                    } catch (Exception ignore) {
                    }
                }

                String first = unquote(r[1]);
                String last = unquote(r[2]);
                int year = dateToYear(r[3]); // "dd.MM.yyyy" to Jahr

                Person p = new Person(id, first, last, year, addr);

                if (r.length >= 6) {
                    p.setGender(unquote(r[5]));
                }
                return p;
            }
        }
        throw new IllegalArgumentException("Person mit Id " + personId + " nicht gefunden.");
    }

    // Update
    public int update(Person person) {
        ArrayList<String[]> rows = readAllRaw();
        int affected = 0;

        int addressId = ensureAddressExists(person.getAddress());

        for (int i = 1; i < rows.size(); i++) {
            String[] r = rows.get(i);
            boolean rowOk = (r != null && r.length >= 5 && isNumeric(unquote(r[0])));
            if (rowOk) {
                int id = parseIntSafe(unquote(r[0]));
                if (id == person.getId()) {
                    r[1] = quote(safe(person.getFirstName()));
                    r[2] = quote(safe(person.getLastName()));
                    // r[3] = Geburtsdatum belassen um genaues Datum nicht zu überschreiben)
                    r[4] = quote(String.valueOf(addressId));
                    if (r.length >= 6) {
                        r[5] = quote(safe(person.getGender()));
                    }
                    // r[6] = PM-Id belassen (oder eigene Update-Variante bauen)
                    affected = affected + 1;
                }
            }
        }
        writeAllRaw(rows);
        return affected;
    }

    // delete
    public Person delete(int personId) {
        Person existing = get(personId);

        ArrayList<String[]> rows = readAllRaw();
        ArrayList<String[]> kept = new ArrayList<String[]>();

        if (rows.size() > 0) { // Header beibehalten
            kept.add(rows.get(0));
        }

        for (int i = 1; i < rows.size(); i++) {// Datenzeilen filtern
            String[] r = rows.get(i);
            boolean rowOk = (r != null && r.length > 0 && isNumeric(unquote(r[0])));
            if (rowOk) {
                int id = parseIntSafe(unquote(r[0]));
                if (id != personId) {
                    kept.add(r);
                }
            } else {
                kept.add(r); // leere/sonstige Zeilen beibehalten
            }
        }

        writeAllRaw(kept);
        return existing;
    }

    // alle Personen lesen
    public ArrayList<Person> readAll() {
        ArrayList<Person> list = new ArrayList<Person>();
        ArrayList<String[]> rows = readAllRaw();

        for (int i = 1; i < rows.size(); i++) {
            String[] r = rows.get(i);
            String idStr = (r != null && r.length >= 1) ? unquote(r[0]) : "";
            boolean rowOk = (r != null && r.length >= 5 && idStr.trim().length() > 0 && isNumeric(idStr));
            if (rowOk) {
                int id = parseIntSafe(idStr);
                String fn = unquote(r[1]);
                String ln = unquote(r[2]);
                int year = dateToYear(r[3]);
                int addrId = parseIntSafe(unquote(r[4]));

                Address addr = null;
                if (addrId > 0) {
                    try {
                        addr = addressReader.get(addrId);
                    } catch (Exception ignore) {
                    }
                }

                Person p = new Person(id, fn, ln, year, addr);
                if (r.length >= 6) {
                    p.setGender(unquote(r[5]));
                }
                list.add(p);
            }
        }
        return list;
    }

    // CSV I/O

    // CSV einlesen
    // CSV einlesen – feste Struktur, erste Zeile = Header
    private ArrayList<String[]> readAllRaw() {
        ArrayList<String[]> rows = new ArrayList<String[]>();

        if (!Files.exists(filePath)) {
            rows.add(new String[] {
                    "id", "firstname", "lastname", "date of birth", "addressId", "gender", "personManagementId"
            });
            return rows;
        }

        try (BufferedReader br = Files.newBufferedReader(filePath)) {
            String header = br.readLine();
            if (header == null) {
                rows.add(new String[] {
                        "id", "firstname", "lastname", "date of birth", "addressId", "gender", "personManagementId"
                });
                return rows;
            }

            rows.add(splitCsvLine(header));

            String line;
            while ((line = br.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    rows.add(splitCsvLine(line));
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Fehler beim Lesen von persons.csv", e);
        }
        return rows;
    }

    // CSV überschreiben
    private void writeAllRaw(ArrayList<String[]> rows) {
        try (BufferedWriter bw = Files.newBufferedWriter(filePath)) {
            for (int i = 0; i < rows.size(); i++) {
                String[] r = rows.get(i);
                StringBuilder sb = new StringBuilder();
                for (int j = 0; j < r.length; j++) {
                    if (j > 0) {
                        sb.append(",");
                    }
                    sb.append(r[j] == null ? "" : r[j]);
                }
                bw.write(sb.toString());
                bw.newLine();
            }
        } catch (IOException e) {
            throw new RuntimeException("Fehler beim Schreiben von persons.csv", e);
        }
    }

    private int ensureAddressExists(Address address) { // Adresse prüfen
        if (address == null) {
            return 0;
        }
        if (address.getId() > 0) {
            try {
                return addressReader.get(address.getId()).getId();
            } catch (Exception ignored) {
            }
        }
        return addressReader.create(address);
    }

    // kleine Helfer

    private int dateToYear(String dateStr) {// "dd.MM.yyyy" to Jahr
        String t = unquote(dateStr);
        if (t.length() >= 4) {
            return parseIntSafe(t.substring(t.length() - 4));
        }
        return parseIntSafe(t);
    }

    private boolean isNumeric(String s) {
        if (s == null)
            return false;
        String t = s.trim();
        if (t.length() == 0)
            return false;
        for (int i = 0; i < t.length(); i++) {
            if (!Character.isDigit(t.charAt(i)))
                return false;
        }
        return true;
    }

    private int parseIntSafe(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private String safe(String s) {
        return (s == null) ? "" : s;
    }

    private String[] splitCsvLine(String line) {
        return line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)", -1);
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

    private String quote(String s) {// in Anführungszeichen setzen
        return "\"" + (s == null ? "" : s) + "\"";
    }

    private String yearToDate(int year) { // Jahr to "01.01.yyyy"
        if (year <= 0)
            return "\"\"";
        return quote(String.format("01.01.%04d", year));
    }
}
