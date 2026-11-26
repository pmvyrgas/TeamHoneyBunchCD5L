package honeyyard;

import java.time.LocalDate;
import java.io.Serializable;

// keeps track of the stocks received from each delivery of a product
public class ProductBatch implements Serializable {

    private static final long serialVersionUID = 1L;

    // attributes
    private String batchId;
    private String productId;
    private int quantityReceived;
    private int remainingQuantity;
    private LocalDate deliveryDate;
    private LocalDate expirationDate;

    // constructor
    public ProductBatch(String batchId, String productId, int quantityReceived,
            LocalDate deliveryDate, LocalDate expirationDate){

        // check if all required details are provided
        if (batchId == null || batchId.trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter a batch ID.");
        }

        if (productId == null || productId.trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter a product ID.");
        }

        if (quantityReceived <= 0) {
            throw new IllegalArgumentException("Quantity must be at least 1.");
        }

        if (deliveryDate == null) {
            throw new IllegalArgumentException("Please enter the delivery date.");
        }

        // prevents recording a delivery with a future date
        if (deliveryDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Delivery date cannot be in the future.");
        }

        // expiration date can be null for products that do not expire
        // otherwise, the batch must not be expired upon delivery
        if (expirationDate != null && expirationDate.isBefore(deliveryDate)) {
            throw new IllegalArgumentException("Expiration date cannot be earlier than the delivery date.");
        }

        this.quantityReceived = quantityReceived;

        // both quantities start with the same value
        // only remaining quantity changes when items are sold or returned
        this.remainingQuantity = quantityReceived;
        
        this.deliveryDate = deliveryDate;
        this.expirationDate = expirationDate;
        this.batchId = batchId.trim();
        this.productId = productId.trim();
    }

    // getters
    public String getBatchId() {
        return batchId;
    }

    public String getProductId() {
        return productId;
    }

    public int getQuantityReceived() {
        return quantityReceived;
    }

    public int getRemainingQuantity() {
        return remainingQuantity;
    }

    public LocalDate getDeliveryDate() {
        return deliveryDate;
    }

    public LocalDate getExpirationDate() {
        return expirationDate;
    }

    // deducts the quantity sold from this batch during checkout
    public void deductStock(int quantity) {

        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than 0!");
        }

        // expired stocks cannot be sold even if there are still items left
        if (isExpired()) {
            throw new IllegalStateException("Cannot sell expired stock.");
        }

        // prevents the remaining quantity from becoming negative
        if (quantity > remainingQuantity) {
            throw new IllegalArgumentException("Not enough stock in batch.");
        }

        remainingQuantity -= quantity;
    }

    // checks if all items from this batch have been used up
    // also used by inventory when checking available stocks and expiration alerts
    boolean isEmpty() {
        if (remainingQuantity == 0) {
            return true;
        }
        return false;
    }

    // checks if the expiration date of the batch has already passed
    boolean isExpired() {

        // batches without an expiration date do not expire
        if (expirationDate == null) {
            return false;
        }

        if (expirationDate.isBefore(LocalDate.now())) {
            return true;
        }

        return false;
    }

    // checks if the batch will expire within the number of days set in inventory
    boolean isNearExpiry(int days) {

        // excludes batches without expiration dates and those already expired
        if (expirationDate == null) {
            return false;
        }

        if (isExpired()) {
            return false;
        }

        // determines the last date covered by the near expiry period
        LocalDate limit = LocalDate.now().plusDays(days);

        if (expirationDate.isAfter(limit)) {
            return false;
        }

        return true;
    }

    // returns sold items to this batch when a transaction is voided
    public void restoreStock(int quantity) {

        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than 0!");
        }

        // the restored stock must not exceed the original quantity received
        if (remainingQuantity + quantity > quantityReceived) {
            throw new IllegalArgumentException("Cannot restore more than the quantity received.");
        }

        remainingQuantity += quantity;
    }

    // returns the batch details in a readable format
    @Override
    public String toString() {
        String exp = "No expiration date";

        if (expirationDate != null) {
            exp = expirationDate.toString();
        }

        return batchId + " [" + productId + "] " + remainingQuantity + "/" + quantityReceived
                + " left, delivered: " + deliveryDate + ", expires: " + exp;
    }
}