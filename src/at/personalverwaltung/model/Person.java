package at.personalverwaltung.model;

public class Person {

    private int id;
    private String firstName;
    private String lastName;
    private int birthYear;
    private Address address;
    private String gender;

    public Person() {
    }

    public Person(int id, String firstName, String lastName, int birthYear, Address address) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.birthYear = birthYear;
        this.address = address;
    }

    public Person(int id, String firstName, String lastName, int birthYear, Address address, String gender) {
        this(id, firstName, lastName, birthYear, address);
        this.gender = gender;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public int getBirthYear() {
        return birthYear;
    }

    public void setBirthYear(int birthYear) {
        this.birthYear = birthYear;
    }

    public Address getAddress() {
        return address;
    }

    public void setAddress(Address address) {
        this.address = address;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    @Override
    public String toString() {
        return "Person{id=" + id +
                ", firstName='" + firstName + '\'' +
                ", lastName='" + lastName + '\'' +
                ", birthYear=" + birthYear +
                ", gender=" + (gender == null ? "" : gender) +
                ", address=" + address + "}";
    }
}