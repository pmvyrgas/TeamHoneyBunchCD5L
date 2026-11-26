package honeyyard;

// handles sales operations with limited access to store records
public class Clerk extends User {

    private static final long serialVersionUID = 1L;

    public Clerk(String username, String password, String pin) {
        super(username, password, pin);
    }

    // creates a pending transaction with an empty cart
    // and associates it with the current clerk
    public Transaction startNewTransaction() {
        Transaction newTransaction = new Transaction(this.getUsername());
        return newTransaction;
    }

    // completes a sale by validating the transaction, deducting stock,
    // recording the payment, and updating the store's records
    public void processCheckout(Transaction transaction, double amountPaid,
            Inventory inventory, TransactionRecords records, CashWallet wallet) {

        // ensures that all required objects are available before processing the sale
        if (transaction == null || inventory == null || records == null || wallet == null) {
            throw new IllegalArgumentException("Missing transaction, inventory, records, or wallet.");
        }

        // prevents clerks from completing transactions created by other clerks
        if (!getUsername().equalsIgnoreCase(transaction.getClerkUsername())) {
            throw new SecurityException("You can only complete your own sale.");
        }

        // prevents duplicate sales records and repeated stock deductions
        if (records.findTransactionById(transaction.getTransactionId()) != null) {
            throw new IllegalStateException("Transaction is already recorded.");
        }

        // ensures that the sale is still pending, the cart is not empty, and the payment is sufficient
        transaction.proceedCheckout(amountPaid);

        // checks the availability of all items before deducting any stock
        // to prevent partial stock deduction if one item has insufficient stock
        for (TransactionItem item : transaction.getItems()) {
            int available = inventory.getTotalStock(item.getProduct().getProductId());

            if (item.getQuantity() > available) {
                throw new IllegalArgumentException("Not enough stock for " + item.getProduct().getName() + ". Only " + available + " left in stock.");
            }
        }

        // deducts stock using first expiry first out so batches with earlier expiration dates are sold first
        // each item keeps track of the batches used for possible stock restoration
        for (TransactionItem item : transaction.getItems()) {
            inventory.deductStock(item.getProduct().getProductId(), item.getQuantity(), item);
        }

        // finalizes the transaction after all purchased quantities have been deducted
        transaction.markCompleted(amountPaid);

        // keeps a record of the completed sale for sales history and reporting
        records.addTransactionRecord(transaction);

        // records the sale as a cash inflow and updates the wallet balance
        wallet.recordSale(transaction);

        // saves the affected records so the changes persist after closing the application
        inventory.saveData();
        records.saveData();
        wallet.saveData();
    }
}