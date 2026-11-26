package honeyyard;

import java.io.Serializable;

// contains the common attributes and operations of managers and clerks
public abstract class User implements Serializable {

    private static final long serialVersionUID = 1L;

    // attributes
    private String username;
    private String password;
    private String pin;

    // initializes the account credentials inherited by both manager and clerk
    public User(String username, String password, String pin) {

        // ensures that every user has valid login credentials
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username cannot be empty.");
        }

        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Password cannot be empty.");
        }

        // requires a 6-digit pin for authorizing restricted operations
        if (pin == null || !pin.matches("[0-9]{6}")) {
            throw new IllegalArgumentException("PIN must be 6 digits.");
        }

        this.username = username.trim();
        this.password = password;
        this.pin = pin;
    }

    // getter
    public String getUsername() {
        return username;
    }

    // verifies the user's password during login
    public boolean checkPassword(String enteredPassword) {
        return password.equals(enteredPassword);
    }

    // verifies the user's pin before allowing restricted operations
    public boolean isAuthorized(String enteredPin) {
        return pin.equals(enteredPin);
    }

    // reverses a completed sale by refunding the payment, restoring stock,
    // and updating the transaction status while retaining its original record
    public void authorizeVoid(String enteredPin, String transactionId,
            Inventory inventory, TransactionRecords records, CashWallet wallet) {

        // ensures that all required objects are available before reversing the sale
        if (records == null || inventory == null || wallet == null) {
            throw new IllegalArgumentException("Missing transaction records, inventory, or wallet.");
        }

        // requires authorization before making changes to a completed sale
        if (!isAuthorized(enteredPin)) {
            throw new SecurityException("Invalid PIN. Cannot void the transaction.");
        }

        // retrieves the original transaction to be voided
        Transaction transaction = records.findTransactionById(transactionId);

        if (transaction == null) {
            throw new IllegalArgumentException("Transaction was not found.");
        }

        // clerks can only void their own sales while managers can void any sale
        if (this instanceof Clerk && !getUsername().equalsIgnoreCase(transaction.getClerkUsername())) {
            throw new SecurityException("You can only void your own transactions.");
        }

        // ensures that only completed transactions can be voided
        // and prevents the same transaction from being voided twice
        transaction.checkCanBeVoided();

        // checks if all purchased quantities can be safely returned to their original batches
        inventory.validateRestoration(transaction);

        // checks if the wallet has sufficient funds and records the refund
        // as a separate cash outflow to preserve the original sale entry
        wallet.recordRefund(transaction);

        // restores stock to the original batches to maintain accurate batch quantities
        for (TransactionItem item : transaction.getItems()) {
            inventory.restoreStock(item);
        }

        // marks the sale as voided instead of deleting it to preserve transaction history
        // also records the username of the user who authorized the void
        transaction.voidTransaction(getUsername());

        // saves the affected records so the changes persist after closing the application
        inventory.saveData();
        records.saveData();
        wallet.saveData();
    }
}