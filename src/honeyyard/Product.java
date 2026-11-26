package honeyyard;

import java.io.Serializable;

// stores the general details of a product regardless of its available stock
public class Product implements Serializable {

    private static final long serialVersionUID = 1L;

    // attributes
    private String productId;
    private String productName;
    private String productCategory;
    private String productDescription;
    private double sellingPrice;

    // constructor
    public Product(String productId, String name, String category, String description, double price) {
        this.productId = requireText(productId, "a product ID");
        this.productName = requireText(name, "a product name");
        this.productCategory = requireText(category, "a category");
        this.productDescription = requireText(description, "a description");
        this.sellingPrice = requirePrice(price);
    }

    // used when adding or editing a product to make sure no required field is left blank
    private String requireText(String value, String attribute) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter " + attribute + ".");
        }

        // removes leading and trailing spaces
        return value.trim();
    }

    // makes sure the selling price is greater than zero and is not infinity or NaN
    private double requirePrice(double price) {
        if (!Double.isFinite(price) || price <= 0) {
            throw new IllegalArgumentException("Price must be more than 0.");
        }
        return price;
    }

    // getters
    public String getProductId() {
        return productId;
    }

    public String getName() {
        return productName;
    }

    public String getCategory() {
        return productCategory;
    }

    public String getDescription() {
        return productDescription;
    }

    public double getSellingPrice() {
        return sellingPrice;
    }

    // setters
    // accessible within the same package since product editing is handled by inventory
    // product id is not editable since it is used to identify the product in other records
    void setName(String name) {
        this.productName = requireText(name, "a product name");
    }

    void setCategory(String category) {
        this.productCategory = requireText(category, "a category");
    }

    void setDescription(String description) {
        this.productDescription = requireText(description, "a description");
    }

    void setSellingPrice(double sellingPrice) {
        this.sellingPrice = requirePrice(sellingPrice);
    }

    // returns a formatted string containing the basic product details
    public String toString() {
        return productId + " - " + productName + " [" + productCategory + "] PHP" + sellingPrice;
    }
}