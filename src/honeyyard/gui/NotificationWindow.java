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
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.*;

/*
 * shared notification window so messages look the same across all screens
 * success, error, and info versions, each with its own icon
 */

public class NotificationWindow {
	// success message
	public static void showSuccess(Window owner, String title, String message) {
		show(owner, title, message, "success.png");
	}

	// error message
	public static void showError(Window owner, String title, String message) {
		show(owner, title, message, "error.png");
	}

	// information message
	public static void showInfo(Window owner, String title, String message) {
		show(owner, title, message, "info.png");
	}

	// uses the same layout with a different icon depending on the message type
	private static void show(Window owner, String title, String message, String imageName) {

		Stage window = new Stage();
		window.initOwner(owner);

		// parent window is blocked until the notification is closed
		window.initModality(Modality.WINDOW_MODAL);
		window.initStyle(StageStyle.TRANSPARENT);
		window.setResizable(false);

		VBox root = new VBox(14);
		root.setPadding(new Insets(24));
		root.setAlignment(Pos.CENTER);

		// white background with a brown border
		root.setStyle(
		    "-fx-background-color: " + WHITE + ";" +
		    "-fx-background-radius: 22;" +
		    "-fx-border-color: " + DARK_BROWN + ";" +
		    "-fx-border-width: 10;" +
		    "-fx-border-radius: 22;"
		);

		// notification icon from the source folder
		ImageView icon = new ImageView(new Image(
			NotificationWindow.class.getResourceAsStream("/honeyyard/source/" + imageName)
		));

		icon.setFitWidth(55);
		icon.setFitHeight(55);
		icon.setPreserveRatio(true);

		// title
		Label heading = new Label(title);
		heading.setFont(Font.font(FONT, FontWeight.BOLD, 21));
		heading.setTextFill(Color.web(DARK_BROWN));
		heading.setWrapText(true);
		heading.setTextAlignment(TextAlignment.CENTER);

		// long messages wrap inside the window
		Label description = new Label(message);
		description.setFont(Font.font(FONT, 14));
		description.setTextFill(Color.web(DARK_BROWN));
		description.setWrapText(true);
		description.setTextAlignment(TextAlignment.CENTER);

		// close button
		Button close = ButtonStyle.createDialogButton("Okay", DARK_BROWN, WHITE);
		close.setPrefWidth(150);
		close.setPrefHeight(40);

		// enter or esc also closes the notification
		close.setDefaultButton(true);
		close.setCancelButton(true);


		close.setOnAction(e -> window.close());

		root.getChildren().addAll(icon, heading, description, close);

		Scene scene = new Scene(root, 370, 260);

		scene.setFill(Color.TRANSPARENT);

		window.setScene(scene);
		window.centerOnScreen();
		window.showAndWait();
	}
}