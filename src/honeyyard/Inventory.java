package honeyyard;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.UncheckedIOException;
import java.io.BufferedReader;
import java.io.FileReader;

// manages the product catalog, deliveries, available stock and inventory records
public class Inventory {

    // attributes
    private String fileName;
    private ArrayList<Product> products;
    private ArrayList<ProductBatch> batches;

    private int lowStockLimit; // maximum quantity considered low stock
    private int nearExpiryLimit; // number of days before expiration to show an alert

    // constructor
    public Inventory() {
        this.products = new ArrayList<Product>();
        this.batches = new ArrayList<ProductBatch>();
        this.lowStockLimit = 5;
        this.nearExpiryLimit = 30;
        this.fileName = "HoneyYardInventory.dat";
    }

    // checks the manager pin before allowing manager-only inventory operations
    private void requireManager(Manager currentUser, String pin, String action) {
        if (currentUser == null || !currentUser.isAuthorized(pin)) {
            throw new SecurityException("Wrong PIN. Only managers can " + action + ".");
        }
    }

    // finds a product by its id, returns null if not found
    private Product findProduct(String productID) {

        if (productID == null) {
            return null;
        }

        for (Product product : products) {
            if (product.getProductId().equalsIgnoreCase(productID)) {
                return product;
            }
        }

        return null;
    }

    // uses the highest existing product number to generate the next id
    public String nextProductId() {

        int highest = 0;

        for (Product product : products) {
            String id = product.getProductId().toUpperCase(java.util.Locale.ROOT);

            if (id.matches("HY[0-9]+")) {
                highest = Math.max(highest, Integer.parseInt(id.substring(2)));
            }
        }

        return String.format("HY%03d", Math.addExact(highest, 1));
    }

    // adds a new product after checking manager authorization
    public void addProduct(Manager currentUser, String pin, Product newProduct) {

        requireManager(currentUser, pin, "add products");
        addProductRecord(newProduct);
    }

    // validates and adds a product during initialization or regular operations
    private void addProductRecord(Product newProduct) {

        if (newProduct == null) {
            throw new IllegalArgumentException("No product was given.");
        }

        if (findProduct(newProduct.getProductId()) != null) {
            throw new IllegalArgumentException("A product with this ID already exists.");
        }

        checkDuplicate(newProduct);
        products.add(newProduct);
    }

    // checks if another product has the same name, category and description regardless of price
    private void checkDuplicate(Product candidate) {

        for (Product p : products) {

            // excludes the product itself when checking for duplicates
            if (!p.getProductId().equalsIgnoreCase(candidate.getProductId())
                    && p.getName().equalsIgnoreCase(candidate.getName())
                    && p.getCategory().equalsIgnoreCase(candidate.getCategory())
                    && p.getDescription().equalsIgnoreCase(candidate.getDescription())) {

                throw new IllegalArgumentException("This product already exists.");
            }
        }
    }

    // validates all product details before applying any changes
    public void updateProduct(Manager manager, String pin, String id, String name,
            String category, String description, double price) {

        requireManager(manager, pin, "edit products");

        Product product = findProduct(id);

        if (product == null) {
            throw new IllegalArgumentException("Product was not found.");
        }

        // validates the new details without changing the existing product
        Product candidate = new Product(id, name, category, description, price);
        checkDuplicate(candidate);

        // applies the validated changes
        product.setName(candidate.getName());
        product.setCategory(candidate.getCategory());
        product.setDescription(candidate.getDescription());
        product.setSellingPrice(candidate.getSellingPrice());
    }

    // returns a copy of the product list to prevent direct changes to the list
    public ArrayList<Product> getAllProducts() {
        return new ArrayList<Product>(products);
    }

    // records a new delivery after checking manager authorization and expiration
    public void addBatch(Manager currentUser, String pin, String productID,
            int quantityReceived, LocalDate deliveryDate, LocalDate expirationDate) {

        requireManager(currentUser, pin, "add batches");

        if (expirationDate != null && expirationDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("This batch has already expired.");
        }

        addBatchRecord(productID, quantityReceived, deliveryDate, expirationDate);
    }

    // creates a batch record for a new delivery or an imported historical batch
    private void addBatchRecord(String productID, int quantityReceived,
            LocalDate deliveryDate, LocalDate expirationDate) {

        Product product = findProduct(productID);

        if (product == null) {
            throw new IllegalArgumentException(
                    "Product with ID " + productID + " does not exist.");
        }

        // finds the highest batch number already used for this product
        int highestCount = 0;
        String prefix = product.getProductId() + "-";

        for (ProductBatch b : batches) {

            if (b.getProductId().equalsIgnoreCase(product.getProductId())) {

                // extracts the number after the product id
                int num = Integer.parseInt(
                        b.getBatchId().substring(prefix.length()));

                if (num > highestCount) {
                    highestCount = num;
                }
            }
        }

        // generates the next batch id for the product
        String batchId = String.format("%s-%04d",
                product.getProductId(), highestCount + 1);

        ProductBatch newBatch = new ProductBatch(
                batchId, product.getProductId(), quantityReceived,
                deliveryDate, expirationDate);

        batches.add(newBatch);
    }

    // deducts stock from batches expiring first and records where the sold items came from
    public void deductStock(String productID, int quantityToDeduct, TransactionItem item) {

        if (quantityToDeduct <= 0) {
            throw new IllegalArgumentException("Quantity to deduct must be greater than 0.");
        }

        if (item == null) {
            throw new IllegalArgumentException("No transaction item was given.");
        }

        // makes sure the deducted stock belongs to the purchased product
        if (!item.getProduct().getProductId().equalsIgnoreCase(productID)) {
            throw new IllegalArgumentException("Product does not match the transaction item.");
        }

        int availableStock = getTotalStock(productID);

        if (availableStock < quantityToDeduct) {
            throw new IllegalArgumentException(
                    "Insufficient non-expired stock for product: " + productID);
        }

        ArrayList<ProductBatch> productBatches = getBatchesOfProduct(productID);

        // skips expired and empty batches without removing them from inventory
        productBatches.removeIf(b -> b.isExpired() || b.isEmpty());

        // sorts by earliest expiration date, with non-expiring batches last
        productBatches.sort((b1, b2) -> {

            // both batches have no expiration date
            if (b1.getExpirationDate() == null && b2.getExpirationDate() == null) {
                return 0;
            }

            if (b1.getExpirationDate() == null) {
                return 1;
            }

            if (b2.getExpirationDate() == null) {
                return -1;
            }

            return b1.getExpirationDate().compareTo(b2.getExpirationDate());
        });

        // keeps track of how many items still need to be deducted
        int remainingToDeduct = quantityToDeduct;

        for (ProductBatch b : productBatches) {

            if (remainingToDeduct <= 0) {
                break;
            }

            int currentQty = b.getRemainingQuantity();

            // uses the entire batch if it has no more than the quantity needed
            if (currentQty <= remainingToDeduct) {

                remainingToDeduct -= currentQty;
                b.deductStock(currentQty);
                item.addDeduction(b.getBatchId(), currentQty);

            } else {

                // otherwise deducts only what is still needed
                b.deductStock(remainingToDeduct);
                item.addDeduction(b.getBatchId(), remainingToDeduct);
                remainingToDeduct = 0;
            }
        }
    }

    // checks if all sold items can be returned to their original batches before issuing a refund
    public void validateRestoration(Transaction transaction) {

        if (transaction == null) {
            throw new IllegalArgumentException("No transaction was given.");
        }

        // tracks the total quantity to restore per batch across all transaction items
        HashMap<String, Integer> totals = new HashMap<String, Integer>();

        for (TransactionItem item : transaction.getItems()) {

            ArrayList<String> ids = item.getDeductedBatchIds();
            ArrayList<Integer> quantities = item.getDeductedQuantities();

            // each recorded batch id must have a corresponding quantity
            if (ids.size() != quantities.size()) {
                throw new IllegalStateException("Invalid batch history.");
            }

            int restored = 0;

            for (int i = 0; i < ids.size(); i++) {

                ProductBatch batch = findBatch(ids.get(i));
                int quantity = quantities.get(i);

                // checks if the batch exists and belongs to the purchased product
                if (batch == null || quantity <= 0
                        || !batch.getProductId().equalsIgnoreCase(
                                item.getProduct().getProductId())) {

                    throw new IllegalStateException(
                            "Invalid batch history. Cannot void this sale.");
                }

                restored = Math.addExact(restored, quantity);

                int total = Math.addExact(
                        totals.getOrDefault(batch.getBatchId(), 0), quantity);

                // makes sure restored stock will not exceed the original delivery quantity
                if (total > batch.getQuantityReceived() - batch.getRemainingQuantity()) {
                    throw new IllegalStateException(
                            "Cannot restore more than the quantity received.");
                }

                totals.put(batch.getBatchId(), total);
            }

            // makes sure all purchased items are accounted for in the batch records
            if (restored != item.getQuantity()) {
                throw new IllegalStateException(
                        "Incomplete batch history. Cannot void this sale.");
            }
        }
    }

    // returns sold items to the same batches they came from
    public void restoreStock(TransactionItem item) {

        if (item == null) {
            throw new IllegalArgumentException("No transaction item was given.");
        }

        ArrayList<String> batchIds = item.getDeductedBatchIds();
        ArrayList<Integer> quantities = item.getDeductedQuantities();

        // each recorded batch id must have a corresponding quantity
        if (batchIds.size() != quantities.size()) {
            throw new IllegalStateException("Invalid batch history.");
        }

        // checks that all referenced batches still exist before restoring stock
        for (String batchId : batchIds) {

            if (findBatch(batchId) == null) {
                throw new IllegalStateException(
                        "Batch " + batchId + " was not found. Cannot restore stock.");
            }
        }

        // each batch id and its deducted quantity share the same index
        for (int i = 0; i < batchIds.size(); i++) {
            findBatch(batchIds.get(i)).restoreStock(quantities.get(i));
        }
    }

    // finds a batch by its id, returns null if not found
    private ProductBatch findBatch(String batchId) {

        if (batchId == null) {
            return null;
        }

        for (ProductBatch b : batches) {
            if (b.getBatchId().equalsIgnoreCase(batchId)) {
                return b;
            }
        }

        return null;
    }

    // retrieves all batches belonging to a product
    public ArrayList<ProductBatch> getBatchesOfProduct(String productID) {

        ArrayList<ProductBatch> productBatchList = new ArrayList<ProductBatch>();

        Product product = findProduct(productID);

        if (product == null) {
            return productBatchList;
        }

        for (ProductBatch b : batches) {

            if (b.getProductId().equalsIgnoreCase(product.getProductId())) {
                productBatchList.add(b);
            }
        }

        return productBatchList;
    }

    // counts only remaining stock from batches that have not expired
    public int getTotalStock(String productId) {

        int total = 0;

        for (ProductBatch b : getBatchesOfProduct(productId)) {

            if (!b.isExpired()) {
                total += b.getRemainingQuantity();
            }
        }

        return total;
    }

    // retrieves products with available stock between 1 and the low stock limit
    public ArrayList<Product> getLowStockProducts() {

        ArrayList<Product> lowStockList = new ArrayList<Product>();

        for (Product p : products) {

            int totalStock = getTotalStock(p.getProductId());

            if (totalStock > 0 && totalStock <= lowStockLimit) {
                lowStockList.add(p);
            }
        }

        return lowStockList;
    }

    // retrieves products with no stock available for sale
    public ArrayList<Product> getOutOfStockProducts() {

        ArrayList<Product> outOfStockList = new ArrayList<Product>();

        for (Product p : products) {

            if (getTotalStock(p.getProductId()) == 0) {
                outOfStockList.add(p);
            }
        }

        return outOfStockList;
    }

    // retrieves expired batches that still have stock left
    public ArrayList<ProductBatch> getExpiredBatches() {

        ArrayList<ProductBatch> expiredList = new ArrayList<ProductBatch>();

        for (ProductBatch b : batches) {

            if (b.isExpired() && !b.isEmpty()) {
                expiredList.add(b);
            }
        }

        return expiredList;
    }

    // retrieves batches with remaining stock that will expire within the set period
    public ArrayList<ProductBatch> getNearExpiryBatches() {

        ArrayList<ProductBatch> nearExpiryList = new ArrayList<ProductBatch>();

        for (ProductBatch b : batches) {

            if (b.isNearExpiry(nearExpiryLimit) && !b.isEmpty()) {
                nearExpiryList.add(b);
            }
        }

        return nearExpiryList;
    }

    // imports the initial products and batches during first-time setup
    void initializeInventory() {

        // skips initialization if inventory already exists
        if (new File(fileName).exists() || !products.isEmpty() || !batches.isEmpty()) {
            return;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader("HoneyYardInventory.txt"))) {

            String line;
            String section = "";

            while ((line = reader.readLine()) != null) {

                line = line.trim();

                if (line.isEmpty()) {
                    continue;
                }

                // identifies whether the following lines contain products or batches
                if (line.equals("PRODUCTS") || line.equals("BATCHES")) {
                    section = line;
                    continue;
                }

                String[] data = line.split(",");

                // imports product details
                if (section.equals("PRODUCTS")) {

                    Product product = new Product(data[0], data[1], data[2],
                            data[3], Double.parseDouble(data[4]));

                    addProductRecord(product);
                }

                // imports batch records
                else if (section.equals("BATCHES")) {

                    LocalDate delivery = LocalDate.parse(data[2]);
                    LocalDate expiration = null;

                    // n/a means the batch has no expiration date
                    if (!data[3].equals("N/A")) {
                        expiration = LocalDate.parse(data[3]);
                    }

                    // allows historical batches that may have expired since delivery
                    addBatchRecord(data[0], Integer.parseInt(data[1]),
                            delivery, expiration);
                }
            }

        } catch (IOException e) {
            throw new UncheckedIOException("Cannot import initial inventory.", e);
        }

        saveData();
    }

    // saves both lists to the inventory file
    public void saveData() {

        try (ObjectOutputStream out = new ObjectOutputStream(
                new FileOutputStream(fileName))) {

            out.writeObject(products);
            out.writeObject(batches);

        } catch (IOException e) {

            throw new UncheckedIOException(
                    "Cannot save the inventory file " + fileName, e);
        }
    }

    // loads the saved lists in the same order they were written
    public void loadData() {

        File file = new File(fileName);

        if (!file.exists()) {
            return;
        }

        try (ObjectInputStream in = new ObjectInputStream(
                new FileInputStream(file))) {

            products = (ArrayList<Product>) in.readObject();
            batches = (ArrayList<ProductBatch>) in.readObject();

        } catch (IOException e) {

            throw new UncheckedIOException(
                    "Cannot read the inventory file " + fileName, e);

        } catch (ClassNotFoundException e) {

            throw new IllegalStateException("Cannot load the saved inventory data.", e);
        }
    }
}