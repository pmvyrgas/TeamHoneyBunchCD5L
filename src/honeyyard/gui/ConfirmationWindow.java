package honeyyard.gui;

import static honeyyard.gui.Theme.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.*;

/*
 * note: use this before an action that needs confirmation
 * for pin protected actions, use AuthorizationWindow
 */

public class ConfirmationWindow {

	private boolean confirmed = false;

	// open the window and return the user's decision
	public static boolean show(Window owner, String title, String message) {

		ConfirmationWindow confirmation = new ConfirmationWindow();
		confirmation.createWindow(owner, title, message);

		return confirmation.confirmed;
	}

	private void createWindow(Window owner, String title, String message) {

		Stage window = new Stage();
		window.initOwner(owner);

		// prevent interaction with the parent window while waiting for confirmation
		window.initModality(Modality.WINDOW_MODAL);
		window.initStyle(StageStyle.TRANSPARENT);
		window.setResizable(false);

		VBox root = new VBox(18);
		root.setPadding(new Insets(24));
		root.setAlignment(Pos.CENTER);

		// white interior with a 10-pixel brown frame
		root.setStyle(
			"-fx-background-color: " + DARK_BROWN + ", white;" +
			"-fx-background-insets: 0, 10;" +
			"-fx-background-radius: 22, 14;"
		);

		// title
		Label heading = new Label(title);
		heading.setFont(Font.font(FONT, FontWeight.BOLD, 22));
		heading.setTextFill(Color.web(DARK_BROWN));

		// message explaining the action being confirmed
		Label description = new Label(message);
		description.setFont(Font.font(FONT, 14));
		description.setTextFill(Color.web(DARK_BROWN));
		description.setWrapText(true);
		description.setAlignment(Pos.CENTER);
		description.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);

		// buttons
		Button cancel = ButtonStyle.createDialogButton("Cancel", "#EADFC9", DARK_BROWN);
		Button confirm = ButtonStyle.createDialogButton("Confirm", DARK_BROWN, "white");

		cancel.setCancelButton(true);

		// confirmed remains false if the user cancels
		cancel.setOnAction(e -> window.close());

		// return true only when the user explicitly confirms
		confirm.setOnAction(e -> {
			confirmed = true;
			window.close();
		});

		// place both buttons beside each other
		HBox buttons = new HBox(10, cancel, confirm);
		buttons.setAlignment(Pos.CENTER);

		root.getChildren().addAll(heading, description, buttons);

		Scene scene = new Scene(root, 370, 210);
		scene.setFill(Color.TRANSPARENT);

		window.setScene(scene);
		window.centerOnScreen();

		// wait for the user to make a decision before returning the result
		window.showAndWait();
	}

}