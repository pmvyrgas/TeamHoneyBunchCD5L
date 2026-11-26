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

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import static honeyyard.gui.Theme.*;

/*
 * colored status label shared by all screens so statuses look the same everywhere
 */

public class StatusBadge {

    // status badge with colors based on the status
    public static Label create(String status) {

        String background;
        String textColor;

        // green for completed sales, in stock, and available batches
        // also used for the stock count in the clerk dashboard's quick stock check
        if(status.equalsIgnoreCase("Completed") || status.equalsIgnoreCase("In Stock") || status.equalsIgnoreCase("Available") || status.endsWith(" available")) {
            background = LIGHT_GREEN;
            textColor = GREEN;

        // yellow for low stock, near expiry, and pending sales
        // also used for the low stock count in the quick stock check and new sale window
        } else if(status.equalsIgnoreCase("Low Stock") || status.equalsIgnoreCase("Near Expiry") || status.equalsIgnoreCase("Pending") || status.endsWith(" left")) {
            background = LIGHT_YELLOW;
            textColor = BROWN;

        // red for voided sales, out of stock, and expired batches
        } else if(status.equalsIgnoreCase("Voided") || status.equalsIgnoreCase("Out of Stock") || status.equalsIgnoreCase("Expired")) {
            background = LIGHT_RED;
            textColor = RED;

        // beige for everything else, like sale and refund in cash flow
        } else {
            background = BEIGE;
            textColor = DARK_BROWN;
        }

        // statuses are saved in all caps, shown here in normal capitalization
        if(status.equalsIgnoreCase("Completed")) {
            status = "Completed";
        } else if(status.equalsIgnoreCase("Voided")) {
            status = "Voided";
        } else if(status.equalsIgnoreCase("Pending")) {
            status = "Pending";
        }

        // rounded badge with bold text
        Label label = new Label(status);
        label.setAlignment(Pos.CENTER);
        label.setFont(Font.font(FONT, FontWeight.BOLD, 12));
        label.setTextFill(Color.web(textColor));
        label.setPadding(new Insets(5, 12, 5, 12));
        label.setStyle(
            "-fx-background-color: " + background + ";" +
            "-fx-background-radius: 20;"
        );

        return label;
    }
}