package honeyyard;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.UUID;

// manages the cart, payment details, and status of a transaction
public class Transaction implements Serializable {

    private static final long serialVersionUID = 1L;

    // transaction statuses
    public static final String PENDING = "PENDING";
    public static final String COMPLETED = "COMPLETED";
    public static final String VOIDED = "VOIDED";

    // attributes
    private String transactionId;
    private String clerkUsername;
    private ArrayList<TransactionItem> items;
    private LocalDateTime transactionDate;
    private String status;

    // customer of the sale, walk-in when no name is given
    private String customerName;

    // payment details
    private double totalAmount;
    private double amountPaid;
    private double change;

    // void details
    private LocalDateTime voidDate;
    private String voidedBy;

    // constructor
    public Transaction(String clerkUsername) {
        this.clerkUsername = clerkUsername;
        this.items = new ArrayList<>();

        // generates a unique id for each transaction
        this.transactionId = UUID.randomUUID().toString();
        this.transactionDate = LocalDateTime.now();

        this.status = PENDING;
        this.customerName = "Walk-in";
        this.totalAmount = 0.0;
        this.amountPaid = 0.0;
        this.change = 0.0;
    }

    // getters
    public String getTransactionId() {
        return transactionId;
    }

    public String getClerkUsername() {
        return clerkUsername;
    }

    // customer name of the sale, walk-in when no name was saved
    public String getCustomerName() {
        if (customerName == null || customerName.trim().isEmpty()) {
            return "Walk-in";
        }
        return customerName;
    }

    // sets the customer name while the sale is pending, a blank name is saved as walk-in
    public void setCustomerName(String customerName) {
        if (!isPending()) {
            throw new IllegalStateException("Transaction is no longer pending.");
        }

        if (customerName == null || customerName.trim().isEmpty()) {
            this.customerName = "Walk-in";
        } else {
            this.customerName = customerName.trim();
        }
    }

    public LocalDateTime getTransactionDate() {
        return transactionDate;
    }

    public LocalDateTime getVoidDate() {
        return voidDate;
    }

    public String getVoidedBy() {
        return voidedBy;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public ArrayList<TransactionItem> getItems() {
        return new ArrayList<>(items);
    }

    public double getAmountPaid() {
        return amountPaid;
    }

    public double getChange() {
        return change;
    }

    public String getStatus() {
        return status;
    }

    // checks the transaction status
    public boolean isPending() {
        return status.equals(PENDING);
    }

    public boolean isVoided() {
        return status.equals(VOIDED);
    }


    /* cart management
     * changes to the cart are only allowed while the transaction is pending
     * stock is checked but not deducted until checkout
     */

    // adds a product to the cart or increases its quantity if already added
    public void addItem(Product product, int quantity, Inventory inventory) {

        if (!isPending()) {
            throw new IllegalStateException("Transaction is no longer pending.");
        }

        if (product == null) {
            throw new IllegalArgumentException("Please select a product.");
        }

        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than 0.");
        }

        int available = inventory.getTotalStock(product.getProductId());

        // checks if the product is already in the cart
        for (TransactionItem item : items) {
            if (item.getProduct().getProductId().equals(product.getProductId())) {

                // includes the quantity already in the cart when checking stock
                if (item.getQuantity() + quantity > available) {
                    throw new IllegalArgumentException("Not enough stock. Only " + available + " left in stock.");
                }

                item.setQuantity(item.getQuantity() + quantity);
                recalculateTotal();
                return;
            }
        }

        // checks available stock before adding a new item
        if (quantity > available) {
            throw new IllegalArgumentException("Not enough stock. Only " + available + " left in stock.");
        }

        TransactionItem newItem = new TransactionItem(product, quantity);
        items.add(newItem);
        recalculateTotal();
    }

    // changes the quantity of an existing item in the cart
    public void updateItemQuantity(String productId, int newQuantity, Inventory inventory) {

        if (!isPending()) {
            throw new IllegalStateException("Transaction is no longer pending.");
        }

        if (productId == null || productId.trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter a product ID.");
        }

        if (newQuantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than 0.");
        }

        int available = inventory.getTotalStock(productId);

        if (newQuantity > available) {
            throw new IllegalArgumentException("Not enough stock. Only "
                    + available + " left in stock.");
        }

        for (TransactionItem item : items) {
            if (item.getProduct().getProductId().equals(productId)) {
                item.setQuantity(newQuantity);
                recalculateTotal();
                return;
            }
        }

        throw new IllegalArgumentException("Product was not found in the cart.");
    }

    // removes an item from the cart
    public void removeItem(String productId) {

        if (!isPending()) {
            throw new IllegalStateException("Transaction is no longer pending.");
        }

        if (productId == null || productId.trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter a product ID.");
        }

        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getProduct().getProductId().equals(productId)) {
                items.remove(i);
                recalculateTotal();
                return;
            }
        }

        throw new IllegalArgumentException("Product was not found in the cart.");
    }

    // updates the total amount whenever the cart changes
    public void recalculateTotal() {
        totalAmount = 0.0;

        for (TransactionItem item : items) {
            totalAmount += item.calculateSubtotal();
        }
    }


    // checkout and payment

    // checks the transaction and payment before stock is deducted
    public void proceedCheckout(double paymentAmount) {
        if (!isPending()) {
            throw new IllegalStateException("Only pending transactions can proceed to checkout.");
        }

        if (items.isEmpty()) {
            throw new IllegalStateException("Cannot checkout with an empty cart.");
        }

        if (!Double.isFinite(paymentAmount) || paymentAmount < totalAmount) {
            throw new IllegalStateException("Invalid or insufficient payment amount.");
        }
    }

    // finalizes the payment and marks the transaction as completed
    public void markCompleted(double paymentAmount) {
        proceedCheckout(paymentAmount);

        this.amountPaid = paymentAmount;
        this.change = paymentAmount - totalAmount;
        this.status = COMPLETED;

        // records the actual date and time of checkout
        this.transactionDate = LocalDateTime.now();
    }


    // transaction voiding

    // checks if the transaction can be voided before processing the refund
    public void checkCanBeVoided() {
        if (isVoided()) {
            throw new IllegalStateException("Transaction is already voided.");
        }

        if (!status.equals(COMPLETED)) {
            throw new IllegalStateException("Only completed transactions can be voided.");
        }
    }

    // marks the transaction as voided without removing the original sale
    void voidTransaction(String username) {
        checkCanBeVoided();

        this.status = VOIDED;

        // keeps the void details separate from the original sale details
        this.voidDate = LocalDateTime.now();
        this.voidedBy = username;
    }
}