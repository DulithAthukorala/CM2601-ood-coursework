/*
 * CM2601 Object Oriented Development - Urban Wildlife Rescue Coordination System
 * Author: Dulith Athukorala | RGU ID: 2522834
 * A member of the public or staff member who reports an incident.
 */
package rescue.model.person;

/**
 * The person who reports an incident. At least one contact detail (phone or email)
 * is required so the coordinator can call back.
 */
public class Reporter extends Person {

    private String email;

    /**
     * @param name  reporter name
     * @param phone phone number (may be blank if an email is given)
     * @param email email address (may be blank if a phone number is given)
     */
    public Reporter(String name, String phone, String email) {
        super(name, phone);
        setEmail(email);
        if (getPhone().isEmpty() && this.email.isEmpty()) {
            throw new IllegalArgumentException("Reporter contact details are required (phone or email).");
        }
    }

    /**
     * Overloaded constructor for a reporter who only gives a phone number.
     *
     * @param name  reporter name
     * @param phone phone number
     */
    public Reporter(String name, String phone) {
        this(name, phone, "");
    }

    public String getEmail() {
        return this.email;
    }

    /**
     * @param email email address; blank is stored as "", otherwise it must look like name@domain
     */
    public void setEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            this.email = "";
            return;
        }
        if (!email.trim().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException("Invalid email address '" + email + "'.");
        }
        this.email = email.trim();
    }

    /**
     * @return phone and/or email joined for display
     */
    public String getContactDetails() {
        if (this.email.isEmpty()) {
            return getPhone();
        }
        if (getPhone().isEmpty()) {
            return this.email;
        }
        return getPhone() + " / " + this.email;
    }

    @Override
    public String getRole() {
        return "Reporter";
    }
}
