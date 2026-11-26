package honeyyard;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

// represents an individual cash inflow or outflow
public class CashEntry implements Serializable {

    private static final long serialVersionUID = 1L;

    // attributes
    private String entryId;
    private String referenceId;
    private String type;
    private double amount;
    private LocalDateTime dateTime;
    private String customerName;

    // constructor
    public CashEntry(double amount, String referenceId, String type, String customerName) {

        if (type == null || type.trim().isEmpty()) {
            throw new IllegalArgumentException("Cash entry type is required.");
        }

        if (!Double.isFinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Cash entry amount must be greater than 0.");
        }

        this.entryId = UUID.randomUUID().toString();
        this.referenceId = referenceId;
        this.type = type;
        this.amount = amount;
        this.dateTime = LocalDateTime.now();
        this.customerName = customerName;
    }

    // getters
    public String getEntryId() {
        return entryId;
    }

    public String getReferenceId() {
        return referenceId;
    }

    public String getType() {
        return type;
    }

    public double getAmount() {
        return amount;
    }

    public LocalDateTime getDateTime() {
        return dateTime;
    }

    // customer of the sale or refund, walk-in when no name was saved
    public String getCustomerName() {
        if (customerName == null || customerName.trim().isEmpty()) {
            return "Walk-in";
        }
        return customerName;
    }

    // returns the formatted cash entry details
    @Override
    public String toString() {
        return type + " | " + String.format("%.2f", amount) + " | ref: " + referenceId + " | " + dateTime;
    }
}