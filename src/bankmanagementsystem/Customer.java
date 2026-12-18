package bankmanagementsystem;

import java.time.LocalDateTime;

/**
 * Represents a registered bank customer.
 */
public class Customer {
    private final long customerId;
    private String fullName;
    private String email;
    private String phone;
    private String address;
    private final LocalDateTime createdAt;

    public Customer(long customerId, String fullName, String email, String phone, String address) {
        this(customerId, fullName, email, phone, address, LocalDateTime.now());
    }

    public Customer(long customerId, String fullName, String email, String phone,
                    String address, LocalDateTime createdAt) {
        this.customerId = customerId;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.address = address;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public long getCustomerId() {
        return customerId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
