package at.personalverwaltung.ui;

import at.personalverwaltung.model.Address;
import at.personalverwaltung.model.Person;
import at.personalverwaltung.model.PersonManagement;
import at.personalverwaltung.persistence.AddressReader;
import at.personalverwaltung.persistence.PersonReader;
import at.personalverwaltung.persistence.PersonManagementReader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;

public class App {

    private final Scanner scanner;
    private final AddressReader addressReader;
    private final PersonReader personReader;
    private final PersonManagementReader pmReader;

    private final Map<Integer, String> pmNameById = new HashMap<Integer, String>(); // ausgabe
    private final Map<Integer, Integer> pmIdByPersonId = new HashMap<Integer, Integer>();

    private final Path addressesCsv = Path.of("data/addresses.csv");
    private final Path personsCsv = Path.of("data/persons.csv");
    private final Path pmCsv = Path.of("data/personenManagements.csv");

    public App() { // Konstruktor
        scanner = new Scanner(System.in);

        addressReader = new AddressReader(addressesCsv);
        personReader = new PersonReader(personsCsv, addressReader);
        pmReader = new PersonManagementReader(pmCsv);

        ArrayList<PersonManagement> pms = pmReader.readAll(); // PM: id to name
        for (int i = 0; i < pms.size(); i++) {
            PersonManagement pm = pms.get(i);
            pmNameById.put(pm.getId(), pm.getTitle());
        }

        loadPmIdsFromPersonsCsv(personsCsv); // personId to pmId из persons.csv
    }

    // Menü
    public void start() {
        boolean running = true;

        while (running) {
            System.out.println("===== Menü =====");
            System.out.println("1) Alle Personen anzeigen");
            System.out.println("2) Neue Person erstellen");
            System.out.println("3) Person löschen");
            System.out.println("0) Beenden");
            System.out.print("Wahl: ");

            String choice = scanner.nextLine();

            if (choice.equals("1")) {
                showAllPersons();
            } else if (choice.equals("2")) {
                createPerson();
                loadPmIdsFromPersonsCsv(personsCsv);
            } else if (choice.equals("3")) {
                deletePerson();
                loadPmIdsFromPersonsCsv(personsCsv);
            } else if (choice.equals("0")) {
                running = false;
                System.out.println("Programm beendet.");
            } else {
                System.out.println("Ungültige Eingabe.");
            }
        }
    }

    // show
    private void showAllPersons() {
        ArrayList<Person> people = personReader.readAll();
        System.out.println("Personen (gesamt: " + people.size() + "):");

        for (int i = 0; i < people.size(); i++) {
            Person p = people.get(i);

            String gender = (p.getGender() == null || p.getGender().trim().isEmpty())
                    ? "-"
                    : p.getGender().trim();

            String addrText = "<keine Adresse>";
            Address a = p.getAddress();
            if (a != null) {
                String ctry = a.getCountry();
                String ctryPart = (ctry == null || ctry.trim().isEmpty()) ? "" : ", " + ctry.trim();
                addrText = a.getStreet() + ", " + a.getZip() + " " + a.getCity() + ctryPart;
            }

            int pmId = getPmIdForPerson(p.getId());
            String pmName = getPmName(pmId);

            System.out.println(
                    p.getId() + ": " + p.getFirstName() + " " + p.getLastName() +
                            " (" + p.getBirthYear() + ", " + gender + ") | Adresse: " + addrText +
                            " | PM: " + pmName);
        }
    }

    // Create
    private void createPerson() {
        System.out.print("Vorname: ");
        String firstName = scanner.nextLine();
        System.out.print("Nachname: ");
        String lastName = scanner.nextLine();

        String birthDateStr;
        do {
            System.out.print("Geburtsdatum (dd.MM.yyyy): ");
            birthDateStr = scanner.nextLine().trim();
            if (!isValidDate(birthDateStr)) {
                System.out.println("Ungültiges Datum. Beispiel: 25.06.2010");
            }
        } while (!isValidDate(birthDateStr));

        int birthYear = extractYear(birthDateStr);

        System.out.print("Straße: ");
        String street = scanner.nextLine();
        System.out.print("PLZ: ");
        String zip = scanner.nextLine();
        System.out.print("Stadt: ");
        String city = scanner.nextLine();
        System.out.print("Land: ");
        String country = scanner.nextLine();

        System.out.print("Geschlecht (m/w/d): ");
        String gender = scanner.nextLine();

        System.out.println("Verfügbares Personen-Management (0 = keines):");
        java.util.List<Integer> pmIds = new java.util.ArrayList<>(pmNameById.keySet());
        java.util.Collections.sort(pmIds);
        for (int i = 0; i < pmIds.size(); i++) {
            int id = pmIds.get(i);
            System.out.println("  " + id + ") " + pmNameById.get(id));
        }
        System.out.print("PM-Id: ");
        int chosenPmId = parseIntSafe(scanner.nextLine());
        if (!pmNameById.containsKey(chosenPmId)) {
            chosenPmId = 0;
        }

        Address a = new Address(0, street, zip, city, country);
        Person p = new Person(0, firstName, lastName, birthYear, a);
        p.setGender(gender);

        int id = personReader.create(p, chosenPmId, birthDateStr);
        System.out.println("Neue Person mit Id " + id + " erstellt.");
    }

    // Delete
    private void deletePerson() {
        System.out.print("Id der zu löschenden Person: ");
        int id = parseIntSafe(scanner.nextLine());
        try {
            Person deleted = personReader.delete(id);
            System.out.println("Gelöscht: " + deleted);
        } catch (Exception e) {
            System.out.println("Fehler: Person nicht gefunden.");
        }
    }

    private void loadPmIdsFromPersonsCsv(Path personsCsvPath) { // personId to pmId aus persons.csv
        pmIdByPersonId.clear();
        try {
            java.util.List<String> lines = Files.readAllLines(personsCsvPath);
            if (lines == null || lines.size() == 0) {
                return;
            }

            int idx = 0;
            while (idx < lines.size()) {
                String hdr = lines.get(idx);
                boolean hasComma = (hdr != null && hdr.indexOf(',') >= 0);
                if (hasComma) {
                    break;
                }
                idx = idx + 1;
            }

            idx = idx + 1;

            while (idx < lines.size()) {
                String line = lines.get(idx);
                idx = idx + 1;

                boolean hasData = (line != null && line.trim().length() > 0);
                if (hasData) {
                    String[] cols = line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)", -1);
                    if (cols.length >= 7) {
                        int personId = parseIntSafe(unquote(cols[0]));
                        int pmId = parseIntSafe(unquote(cols[6]));
                        pmIdByPersonId.put(personId, pmId);
                    }
                }
            }
        } catch (IOException e) {
        }
    }

    // kleine Utils
    private int getPmIdForPerson(int personId) {
        Integer pmId = pmIdByPersonId.get(personId);
        return (pmId == null) ? 0 : pmId.intValue();
    }

    private String getPmName(int pmId) {
        if (pmId <= 0)
            return "<kein PM>";
        String name = pmNameById.get(pmId);
        return (name == null || name.trim().isEmpty()) ? "<kein PM>" : name;
    }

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

    private int extractYear(String dateStr) { // dd.MM.yyyy to Jahr
        if (dateStr == null)
            return 0;
        String t = dateStr.trim();
        if (t.length() >= 10 && t.charAt(2) == '.' && t.charAt(5) == '.') {
            return parseIntSafe(t.substring(6, 10));
        }
        return parseIntSafe(t);
    }

    private boolean isValidDate(String s) { // Datum prüfen
        if (s == null)
            return false;
        String t = s.trim();
        if (t.length() != 10)
            return false;
        if (t.charAt(2) != '.' || t.charAt(5) != '.')
            return false;

        try {
            int day = Integer.parseInt(t.substring(0, 2));
            int month = Integer.parseInt(t.substring(3, 5));
            int year = Integer.parseInt(t.substring(6, 10));

            if (year < 1900 || year > 2100)
                return false;
            if (month < 1 || month > 12)
                return false;

            int[] mdays = { 31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31 };
            boolean leap = (year % 400 == 0) || (year % 4 == 0 && year % 100 != 0);
            if (leap)
                mdays[1] = 29;

            return day >= 1 && day <= mdays[month - 1];
        } catch (Exception e) {
            return false;
        }
    }
}