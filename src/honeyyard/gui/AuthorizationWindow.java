package honeyyard.gui;

import static honeyyard.gui.Theme.*;
import honeyyard.User;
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
 * shared pin authorization window for restricted actions, like adding or updating products,
 * recording deliveries, registering clerks, and voiding sales
 */

public class AuthorizationWindow {

	// pin saved after successful verification
	private String authorizedPin;

	// authorization window, returns the verified pin or null
	public static String show(Window owner, User user, String action) {

		AuthorizationWindow authorization = new AuthorizationWindow();
		authorization.createWindow(owner, user, action);

		return authorization.authorizedPin;
	}

	private void createWindow(Window owner, User user, String action) {

		Stage window = new Stage();
		window.initOwner(owner);

		// parent window is blocked while the pin is being entered
		window.initModality(Modality.WINDOW_MODAL);
		window.initStyle(StageStyle.TRANSPARENT);
		window.setResizable(false);

		VBox root = new VBox(14);
		root.setPadding(new Insets(24));
		root.setAlignment(Pos.CENTER);

		// white interior with a 10-pixel brown frame
		root.setStyle(
			"-fx-background-color: " + DARK_BROWN + ", white;" +
			"-fx-background-insets: 0, 10;" +
			"-fx-background-radius: 22, 14;"
		);

		// header
		Label title = new Label("Authorization Required");
		title.setFont(Font.font(FONT, FontWeight.BOLD, 22));
		title.setTextFill(Color.web(DARK_BROWN));

		// action that needs authorization
		Label message = new Label(action);
		message.setFont(Font.font(FONT, 14));
		message.setTextFill(Color.web(DARK_BROWN));
		message.setWrapText(true);
		message.setAlignment(Pos.CENTER);

		Label instruction = new Label("Enter your 6-digit PIN to continue.");
		instruction.setFont(Font.font(FONT, 13));
		instruction.setTextFill(Color.web(DARK_BROWN));

		// password field hides the entered pin
		PasswordField pinField = new PasswordField();
		pinField.setPromptText("Enter PIN");
		pinField.setAlignment(Pos.CENTER);
		pinField.setPrefHeight(44);
		pinField.setStyle(
			"-fx-background-color: white;" +
			"-fx-background-radius: 15;" +
			"-fx-border-color: " + YELLOW + ";" +
			"-fx-border-radius: 15;" +
			"-fx-font-family: '" + FONT + "';" +
			"-fx-font-size: 18;"
		);

		// numbers only, up to six digits
		pinField.setTextFormatter(new TextFormatter<String>(change -> {
			if(change.getControlNewText().matches("[0-9]{0,6}")) {
				return change;
			}
			return null;
		}));

		Label error = new Label("");
		error.setFont(Font.font(FONT, 12));
		error.setTextFill(Color.web("#992417"));
		error.setMinHeight(18);

		// buttons
		Button cancel = ButtonStyle.createDialogButton("Cancel", "#EADFC9", DARK_BROWN);
		Button confirm = ButtonStyle.createDialogButton("Authorize", DARK_BROWN, "white");

		cancel.setCancelButton(true);
		confirm.setDefaultButton(true);

		// authorize button starts disabled
		confirm.setDisable(true);

		// closing without authorization leaves the returned pin as null
		cancel.setOnAction(e -> window.close());

		// authorize button is enabled once six digits are entered
		pinField.textProperty().addListener((obs, oldValue, newValue) -> {
			confirm.setDisable(newValue.length() != 6);

			// previous error clears once a new pin is typed
			error.setText("");
		});

		// pin check against the given user
		confirm.setOnAction(e -> {

			String enteredPin = pinField.getText();

			if(user.isAuthorized(enteredPin)) {

				// verified pin is saved before the window closes
				authorizedPin = enteredPin;
				window.close();

			} else {

				// wrong pin is cleared for another try
				pinField.clear();
				error.setText("Incorrect PIN. Please try again.");
				pinField.requestFocus();
			}
		});

		HBox buttons = new HBox(10, cancel, confirm);
		buttons.setAlignment(Pos.CENTER);

		root.getChildren().addAll(
			title, message, instruction,
			pinField, error, buttons
		);

		Scene scene = new Scene(root, 370, 290);
		scene.setFill(Color.TRANSPARENT);

		window.setScene(scene);
		window.centerOnScreen();

		// waits until the pin is verified or the window is closed
		window.showAndWait();
	}

}