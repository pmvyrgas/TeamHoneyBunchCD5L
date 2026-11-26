package honeyyard.gui;

import static honeyyard.gui.Theme.*;
import java.util.ArrayList;
import honeyyard.CashWallet;
import honeyyard.Clerk;
import honeyyard.Inventory;
import honeyyard.Product;
import honeyyard.Transaction;
import honeyyard.TransactionItem;
import honeyyard.TransactionRecords;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.FontPosture;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Modality;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import honeyyard.Inventory;
import honeyyard.Product;
import honeyyard.ProductBatch;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;

// shared batch details window for clerks and managers
public class ProductBatchesWindow {

    // batch list of the selected product
    public static void show(Window owner, Inventory inventory, Product product) {
        Stage dialog = new Stage();

        if (owner != null) {
            dialog.initOwner(owner);
        }

        // blocks the window behind it until closed, no default title bar so the rounded border shows
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.setResizable(true);

        // yellow outer layer and white inner layer, forming the rounded yellow border
        VBox root = new VBox(14);
        root.setPadding(new Insets(25));
        root.setStyle(
            "-fx-background-color: " + YELLOW + ", white;" +
            "-fx-background-insets: 0, 10;" +
            "-fx-background-radius: 22, 14;"
        );

        // title, with the product name and ID below
        Label heading = createLabel("Product Batches", 21, DARK_BROWN, true);
        Label subtitle = createLabel(
            product.getName() + " (" + product.getProductId() + ")",
            13, BROWN, false
        );

        // close button, also closes with esc
        Button closeButton = ButtonStyle.createCloseButton();
        closeButton.setOnAction(e -> dialog.close());
        closeButton.setCancelButton(true);

        // title on the left, close button on the right
        Region headingSpace = new Region();
        HBox.setHgrow(headingSpace, Priority.ALWAYS);
        HBox headingRow = new HBox(10, heading, headingSpace, closeButton);
        headingRow.setAlignment(Pos.CENTER_LEFT);

        // total stock from non-expired batches
        Label total = createLabel(
            "Available stock: " + inventory.getTotalStock(product.getProductId()),
            14, DARK_BROWN, true
        );

        // table header, widths match the batch rows below
        HBox tableHeader = new HBox(10);
        tableHeader.setPadding(new Insets(10));
        tableHeader.getChildren().addAll(
            column("Batch ID", 105),
            column("Received", 65),
            column("Remaining", 75),
            column("Delivery Date", 105),
            column("Expiration", 105),
            column("Status", 100)
        );

        // delivery batches of the selected product
        VBox rows = new VBox();
        ArrayList<ProductBatch> batches = inventory.getBatchesOfProduct(product.getProductId());
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM d, yyyy");

        for (ProductBatch batch : batches) {
            // expiration date, N/A for non-expiring batches
            LocalDate expiry = batch.getExpirationDate();
            String expiryText;

            if (expiry == null) {
                expiryText = "N/A";
            } else {
                expiryText = expiry.format(formatter);
            }

            // batch status, checked in order: depleted, expired, near expiry within 30 days, then available
            String status;

            if (batch.getRemainingQuantity() == 0) {
                status = "Depleted";
            } else if (expiry != null && expiry.isBefore(LocalDate.now())) {
                status = "Expired";
            } else if (expiry != null && !expiry.isAfter(LocalDate.now().plusDays(30))) {
                status = "Near Expiry";
            } else {
                status = "Available";
            }

            // colored status badge, same width as the status column
            HBox statusBox = new HBox(StatusBadge.create(status));
            statusBox.setAlignment(Pos.CENTER_LEFT);
            statusBox.setPrefWidth(100);

            // batch details row
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(10));
            row.getChildren().addAll(
                column(batch.getBatchId(), 105),
                column(String.valueOf(batch.getQuantityReceived()), 65),
                column(String.valueOf(batch.getRemainingQuantity()), 75),
                column(batch.getDeliveryDate().format(formatter), 105),
                column(expiryText, 105),
                statusBox
            );

            rows.getChildren().addAll(row, divider());
        }

        // message for products with no batches yet
        if (batches.isEmpty()) {
            Label empty = createLabel(
                "No delivery batches have been recorded for this product.",
                13, BROWN, false
            );
            empty.setPadding(new Insets(25));
            rows.getChildren().add(empty);
        }

        // scrollable batch list with the scrollbar hidden
        ScrollPane scroll = new ScrollPane(rows);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle(
            "-fx-background: " + WHITE + ";" +
            "-fx-background-color: " + WHITE + ";"
        );
        VBox.setVgrow(scroll, Priority.ALWAYS);

        root.getChildren().addAll(
            headingRow, subtitle, total, tableHeader, divider(), scroll
        );

     
        Scene scene = new Scene(root, 720, 480);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.centerOnScreen();
        dialog.showAndWait();
    }

    // table cell with bold text and a fixed width
    private static Label column(String text, double width) {
        Label label = createLabel(text, 11, DARK_BROWN, true);
        label.setPrefWidth(width);
        label.setWrapText(true);
        return label;
    }

    // label with font, size, color, and weight
    private static Label createLabel(String text, int size, String color, boolean bold) {
        Label label = new Label(text);

        if (bold) {
            label.setFont(Font.font(FONT, FontWeight.BOLD, size));
        } else {
            label.setFont(Font.font(FONT, FontWeight.NORMAL, size));
        }

        label.setTextFill(Color.web(color));
        return label;
    }

    // thin beige divider
    private static Region divider() {
        Region line = new Region();
        line.setMinHeight(1);
        line.setPrefHeight(1);
        line.setMaxHeight(1);
        line.setStyle("-fx-background-color: #E4D7C0;");
        return line;
    }
}