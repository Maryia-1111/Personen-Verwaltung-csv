package at.personalverwaltung.persistence;

import at.personalverwaltung.model.Address;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

public class AddressReader {

    private final Path filePath;

    public AddressReader(Path filePath) {
        this.filePath = filePath;
    }

    // addresse auslesen
    public ArrayList<Address> readAll() {
        ArrayList<Address> list = new ArrayList<Address>();
        if (!Files.exists(filePath))
            return list;

        try (BufferedReader br = Files.newBufferedReader(filePath)) {
            String header = br.readLine();
            if (header == null) {
                return list; // leere Datei
            }

            String line;
            while ((line = br.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    String[] p = line.split(";", -1);
                    if (p.length >= 5) {
                        int id = parseIntSafe(unquote(p[0]));
                        String st = unquote(p[1]);
                        String zip = unquote(p[2]);
                        String city = unquote(p[3]);
                        String ctry = unquote(p[4]);
                        list.add(new Address(id, st, zip, city, ctry));
                    }
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Fehler beim Lesen von addresses.csv", e);
        }
        return list;
    }

    // CRUD
    // create
    public int create(Address address) {
        ArrayList<Address> all = readAll();
        int maxId = 0;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getId() > maxId) {
                maxId = all.get(i).getId();
            }
        }
        int newId = maxId + 1;
        address.setId(newId);
        all.add(address);
        writeAll(all);
        return newId;
    }

    // read
    public Address get(int addressId) {
        ArrayList<Address> all = readAll();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getId() == addressId) {
                return all.get(i);
            }
        }
        throw new IllegalArgumentException("Adresse mit Id " + addressId + " nicht gefunden.");
    }

    // update
    public int update(Address address) {
        ArrayList<Address> all = readAll();
        int affected = 0;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getId() == address.getId()) {
                all.set(i, address);
                affected = affected + 1;
            }
        }
        writeAll(all);
        return affected;
    }

    // delete
    public Address delete(int addressId) {
        ArrayList<Address> all = readAll();
        Address removed = null;
        ArrayList<Address> kept = new ArrayList<Address>();
        for (int i = 0; i < all.size(); i++) {
            Address a = all.get(i);
            if (a.getId() == addressId && removed == null) {
                removed = a;
            } else {
                kept.add(a);
            }
        }
        if (removed == null) {
            throw new IllegalArgumentException("Adresse mit Id " + addressId + " nicht gefunden.");
        }
        writeAll(kept);
        return removed;
    }

    // aufschreiben
    private void writeAll(ArrayList<Address> list) {
        try (BufferedWriter bw = Files.newBufferedWriter(filePath)) {
            bw.write("id;street;zip;city;country");
            bw.newLine();
            for (int i = 0; i < list.size(); i++) {
                Address a = list.get(i);
                bw.write(a.getId() + ";" +
                        safe(a.getStreet()) + ";" +
                        safe(a.getZip()) + ";" +
                        safe(a.getCity()) + ";" +
                        safe(a.getCountry()));
                bw.newLine();
            }
        } catch (IOException e) {
            throw new RuntimeException("Fehler beim Schreiben von addresses.csv", e);
        }
    }

    // Utils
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