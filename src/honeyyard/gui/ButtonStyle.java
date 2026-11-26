package honeyyard.gui;

import static honeyyard.gui.Theme.*;
import javafx.geometry.Pos;
import javafx.scene.control.Button;

/*
 * shared button styles so buttons look the same across all screens
 * each method creates and styles the button
 */
public class ButtonStyle {

	// base style for the primary, yellow, secondary, and danger buttons
	public static Button createButton(String text, String background, String color) {
		Button button = styled(text, background, color, 20, 13, "8 18");
		button.setPrefHeight(36);
		return button;
	}

	// brown button with white text for main actions
	public static Button createPrimaryButton(String text) {
		return createButton(text, BROWN, "white");
	}

	// yellow button with dark brown text
	public static Button createYellowButton(String text) {
		return createButton(text, YELLOW, DARK_BROWN);
	}

	// beige button with dark brown text for less important actions
	public static Button createSecondaryButton(String text) {
		return createButton(text, "#EADFC9", DARK_BROWN);
	}

	// red button with white text for actions that cannot be undone like voiding a transaction
	public static Button createDangerButton(String text) {
		return createButton(text, "#992417", "white");
	}

	// button for table rows and the new sale window, batches, edit, restock, view sales, and checkout
	public static Button createCompactButton(String text, String background, String color) {
		return styled(text, background, color, 30, 14, "6 14");
	}

	// button for main start new sale, add product, and add new clerk
	public static Button createDashboardButton(String text, String background, String color) {
		Button button = styled(text, background, color, 30, 16, "8 16");
		button.setPrefHeight(38);
		return button;
	}

	// button for popup windows: cancel, save, and authorize
	// uses the default font size so all dialog buttons match
	public static Button createDialogButton(String text, String background, String color) {
		Button button = styled(text, background, color, 20, 0, null);
		button.setPrefSize(145, 40);
		return button;
	}

	// yellow view receipt button in the my sales table
	public static Button createReceiptButton() {
		Button button = styled("View receipt", YELLOW, DARK_BROWN, 20, 14, null);
		button.setPrefWidth(120);
		return button;
	}

	// brown log out button
	public static Button createLogoutButton() {
		Button button = styled("Log Out", BROWN, "white", 30, 14, null);
		button.setPrefSize(90, 30);
		return button;
	}

	// circular brown x button used to close popup windows, also pressing esc closes the window
	public static Button createCloseButton() {
		Button button = new Button("×");
		button.setPrefSize(32, 32);
		button.setMinSize(32, 32);
		button.setMaxSize(32, 32);
		button.setAlignment(Pos.CENTER);
		button.setStyle("-fx-background-color: " + BROWN + ";" +
			"-fx-text-fill: white; -fx-background-radius: 50;" +
			"-fx-font-family: '" + FONT + "'; -fx-font-size: 22px;" +
			"-fx-padding: 0 0 3 0; -fx-cursor: hand;");
		button.setCancelButton(true);
		return button;
	}

	// shared styling used by all the button methods above
	private static Button styled(String text, String background, String color, int radius, int fontSize, String padding) {
		Button button = new Button(text);
		String style = "-fx-background-color: " + background + ";" +
			"-fx-text-fill: " + color + ";" +
			"-fx-background-radius: " + radius + ";" +
			"-fx-font-family: '" + FONT + "'; -fx-font-weight: bold; -fx-cursor: hand;";
		if(fontSize > 0) {
			style += "-fx-font-size: " + fontSize + "px;";
		}
		if(padding != null) {
			style += "-fx-padding: " + padding + ";";
		}
		button.setStyle(style);
		return button;
	}
}