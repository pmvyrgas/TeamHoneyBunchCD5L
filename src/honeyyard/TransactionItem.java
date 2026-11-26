package honeyyard;

import java.io.Serializable;
import java.util.ArrayList;

// represents an individual item in a transaction
public class TransactionItem implements Serializable {

    private static final long serialVersionUID = 1L;

    // attributes
    private Product product;
    private int quantity;
    private double unitPrice;

    // keeps track of the batches used during checkout for stock restoration
    // matching indices in both lists represent one batch deduction
    private ArrayList<String> deductedBatchIds;
    private ArrayList<Integer> deductedQuantities;

    // constructor
    public TransactionItem(Product product, int quantity) {
        if (product == null) {
            throw new IllegalArgumentException("Product cannot be empty.");
        }

        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than 0.");
        }

        this.product = product;
        this.quantity = quantity;

        // keeps the original price even if the product price changes later
        this.unitPrice = product.getSellingPrice();

        this.deductedBatchIds = new ArrayList<String>();
        this.deductedQuantities = new ArrayList<Integer>();
    }

    // getters
    public Product getProduct() {
        return product;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    // calculates the subtotal of the item
    public double calculateSubtotal() {
        return quantity * unitPrice;
    }

    // returns copies of the batch deduction records
    public ArrayList<String> getDeductedBatchIds() {
        return new ArrayList<String>(deductedBatchIds);
    }

    public ArrayList<Integer> getDeductedQuantities() {
        return new ArrayList<Integer>(deductedQuantities);
    }

    // records each batch deduction during checkout
    void addDeduction(String batchId, int quantity) {
        deductedBatchIds.add(batchId);
        deductedQuantities.add(quantity);
    }

    // updates the item quantity when adjusting the cart
    public void setQuantity(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than 0.");
        }

        this.quantity = quantity;
    }

    // returns the formatted item details
    public String getTransactionItemDetails() {
        return "Product: " + product.getName()
                + "\nQuantity: " + quantity
                + "\nUnit Price: PHP " + String.format("%.2f", unitPrice);
    }

    @Override
    public String toString() {
        return getTransactionItemDetails()
                + "\nSubtotal: PHP " + String.format("%.2f", calculateSubtotal());
    }
}