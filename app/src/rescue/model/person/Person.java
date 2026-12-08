/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * Abstract base class of all people in the system.
 */
package rescue.model.person;

/**
 * A person known to the system. Abstract because every person has a concrete role
 * (reporter, coordinator or team member), given by the overridden getRole() method.
 */
public abstract class Person {

    /** Allowed phone format: digits, spaces, +, -, brackets; 7 to 20 characters. */
    protected static final String PHONE_PATTERN = "[+0-9 ()-]{7,20}";

    private String name;
    private String phone;

    /**
     * @param name  full name (required)
     * @param phone phone number (optional; blank means not given)
     */
    protected Person(String name, String phone) {
        setName(name);
        setPhone(phone);
    }

    public String getName() {
        return this.name;
    }

    /**
     * @param name the person's name, must not be blank
     */
    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name must not be empty.");
        }
        this.name = name.trim();
    }

    public String getPhone() {
        return this.phone;
    }

    /**
     * @param phone phone number; blank is stored as "" (not given), otherwise it must match the phone format
     */
    public void setPhone(String phone) {
        if (phone == null || phone.trim().isEmpty()) {
            this.phone = "";
            return;
        }
        if (!phone.trim().matches(PHONE_PATTERN)) {
            throw new IllegalArgumentException("Invalid phone number '" + phone + "'.");
        }
        this.phone = phone.trim();
    }

    /**
     * @return the person's role in the rescue organisation
     */
    public abstract String getRole();

    @Override
    public String toString() {
        return this.name + " (" + getRole() + ")";
    }
}
