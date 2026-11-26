package honeyyard;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;

// manages the store's transaction history
public class TransactionRecords {

    // attributes
    private ArrayList<Transaction> records;
    private String fileName;

    // constructor
    public TransactionRecords() {
        this.records = new ArrayList<>();
        this.fileName = "HoneyYardTransactions.dat";
    }

    // returns a copy of the transaction list
    public ArrayList<Transaction> getRecords() {
        return new ArrayList<>(records);
    }

    // adds a completed transaction to the sales records
    public void addTransactionRecord(Transaction transaction) {

        if (transaction == null) {
            throw new IllegalArgumentException("Transaction cannot be null.");
        }

        // pending transactions should not be included in the sales records
        if (!Transaction.COMPLETED.equals(transaction.getStatus())) {
            throw new IllegalArgumentException("Only completed transactions can be added to records.");
        }

        // prevents the same transaction from being recorded twice
        if (findTransactionById(transaction.getTransactionId()) != null) {
            throw new IllegalArgumentException("Transaction is already recorded.");
        }

        records.add(transaction);
    }


    // sales history and monitoring

    // retrieves the sales records of a specific clerk
    public ArrayList<Transaction> getTransactionByClerk(String clerkUsername) {
        ArrayList<Transaction> clerkTransactions = new ArrayList<>();

        if (clerkUsername == null || clerkUsername.trim().isEmpty()) {
            return clerkTransactions;
        }

        for (Transaction transaction : records) {
            if (transaction.getClerkUsername().equalsIgnoreCase(clerkUsername.trim())) {
                clerkTransactions.add(transaction);
            }
        }

        return clerkTransactions;
    }

    // calculates the total sales of a clerk, excluding voided transactions
    public double getTotalSales(String clerkUsername) {
        double total = 0.0;

        for (Transaction transaction : getTransactionByClerk(clerkUsername)) {
            if (Transaction.COMPLETED.equals(transaction.getStatus())) {
                total += transaction.getTotalAmount();
            }
        }

        return total;
    }

    // retrieves a specific transaction using its id
    public Transaction findTransactionById(String transactionId) {

        if (transactionId == null || transactionId.trim().isEmpty()) {
            return null;
        }

        for (Transaction transaction : records) {
            if (transaction.getTransactionId().equals(transactionId.trim())) {
                return transaction;
            }
        }

        return null;
    }


    // saving and loading

    // saves the transaction records
    public void saveData() {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(fileName))) {

            out.writeObject(records);

        } catch (IOException e) {
            throw new UncheckedIOException("Cannot save the transactions file: " + fileName, e);
        }
    }

    // loads the saved transaction records
    public void loadData() {
        File file = new File(fileName);

        if (!file.exists()) {
            return;
        }

        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(file))) {

            records = (ArrayList<Transaction>) in.readObject();

        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read the transactions file " + fileName, e);

        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Cannot load the saved transaction data.", e);
        }
    }
}