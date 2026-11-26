package honeyyard;

import java.util.ArrayList;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.UncheckedIOException;

// manages the store's cash balance and cash flow history
public class CashWallet {

    // attributes
    private double balance;
    private ArrayList<CashEntry> cashEntries;
    private String fileName;

    // constructor
    public CashWallet() {
        this.balance = 0.0;
        this.cashEntries = new ArrayList<CashEntry>();
        this.fileName = "HoneyYardCashWallet.dat";
    }

    // getters
    public double getBalance() {
        return balance;
    }

    public ArrayList<CashEntry> getCashEntries() {
        return new ArrayList<CashEntry>(cashEntries);
    }

    // checks if a sale or refund has already been recorded
    private boolean hasEntry(String referenceId, String type) {
        for (CashEntry entry : cashEntries) {
            if (type.equals(entry.getType())
                    && referenceId.equals(entry.getReferenceId())) {
                return true;
            }
        }

        return false;
    }

    // records a completed sale and adds its total to the wallet balance
    public void recordSale(Transaction transaction) {

        if (transaction == null) {
            throw new IllegalArgumentException("No transaction was given.");
        }

        if (!Transaction.COMPLETED.equals(transaction.getStatus())) {
            throw new IllegalStateException("Only completed transactions can be recorded as sales.");
        }

        if (hasEntry(transaction.getTransactionId(), "SALE")) {
            throw new IllegalStateException("This sale was already recorded.");
        }

        double amount = transaction.getTotalAmount();

        cashEntries.add(new CashEntry(amount, transaction.getTransactionId(), "SALE", transaction.getCustomerName()));
        balance += amount;
    }

    // records a refund without removing the original sale entry
    public void recordRefund(Transaction transaction) {

        if (transaction == null) {
            throw new IllegalArgumentException("No transaction was given.");
        }

        transaction.checkCanBeVoided();

        String id = transaction.getTransactionId();

        if (!hasEntry(id, "SALE")) {
            throw new IllegalStateException("No recorded sale found for this transaction.");
        }

        if (hasEntry(id, "REFUND")) {
            throw new IllegalStateException("This transaction was already refunded.");
        }

        double amount = transaction.getTotalAmount();

        if (amount > balance) {
            throw new IllegalStateException("Not enough cash in the wallet for this refund.");
        }

        cashEntries.add(new CashEntry(amount, id, "REFUND", transaction.getCustomerName()));
        balance -= amount;
    }

    // filters the cash flow history by sale or refund
    public ArrayList<CashEntry> getEntriesByType(String type) {
        ArrayList<CashEntry> result = new ArrayList<CashEntry>();

        for (CashEntry entry : cashEntries) {
            if (entry.getType().equalsIgnoreCase(type)) {
                result.add(entry);
            }
        }

        return result;
    }

    // saves the wallet balance and cash entry history
    public void saveData() {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(fileName))) {

            out.writeDouble(balance);
            out.writeObject(cashEntries);

        } catch (IOException e) {
            throw new UncheckedIOException("Cannot save the wallet file: " + fileName, e);
        }
    }

    // loads the saved wallet balance and cash entry history
    public void loadData() {
        File file = new File(fileName);

        if (!file.exists()) {
            return;
        }

        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(file))) {

            // reads the data in the same order it was saved
            balance = in.readDouble();
            cashEntries = (ArrayList<CashEntry>) in.readObject();

        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read the wallet file: " + fileName, e);

        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Cannot load the saved wallet data.", e);
        }
    }
}