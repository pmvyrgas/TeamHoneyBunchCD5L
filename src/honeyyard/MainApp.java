package honeyyard;

import java.util.ArrayList;

import honeyyard.gui.LogInScreen;

import javafx.application.Application;
import javafx.stage.Stage;

// initializes the system and launches the application
public class MainApp extends Application {

    private static UserRecords userRecords = new UserRecords();

    // provides access to shared user records
    public static UserRecords getUserRecords() {
        return userRecords;
    }

    @Override
    public void start(Stage primaryStage) {

        // initializes the backend
        Inventory inventory = new Inventory();
        TransactionRecords transactionRecords = new TransactionRecords();
        CashWallet cashWallet = new CashWallet();

        // loads saved accounts or initializes default accounts
        userRecords.loadData();
        ArrayList<User> users = userRecords.getUsers();

        // loads saved inventory or initializes inventory on the first run
        inventory.loadData();
        inventory.initializeInventory();

        // loads saved transaction records and cash flow history
        transactionRecords.loadData();
        cashWallet.loadData();

        // displays the login screen
        primaryStage.setTitle("The Honey Yard Data Management System");

        primaryStage.setScene(LogInScreen.createScene(primaryStage, inventory, transactionRecords, cashWallet, users));

        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}