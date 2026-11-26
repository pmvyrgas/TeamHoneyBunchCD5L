package honeyyard;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;

// manages user accounts, account registration, and data persistence
public class UserRecords {

    private ArrayList<User> users;
    private String fileName;

    // constructor
    public UserRecords() {
        users = new ArrayList<>();
        fileName = "HoneyYardUsers.dat";
    }

    // retrieves all registered user accounts
    public ArrayList<User> getUsers() {
        return users;
    }

    // searches for an existing account for login and duplicate username checking
    public User findUser(String username) {

        // returns null if no valid username is provided
        if (username == null || username.trim().isEmpty()) {
            return null;
        }

        // ignores case when comparing usernames
        for (User user : users) {
            if (user.getUsername().equalsIgnoreCase(username.trim())) {
                return user;
            }
        }

        return null;
    }

    // retrieves only clerk accounts for the manager to view and monitor
    public ArrayList<Clerk> getClerks() {
        ArrayList<Clerk> clerks = new ArrayList<>();

        // checks the actual user type before casting since the list contains both user types
        for (User user : users) {
            if (user instanceof Clerk) {
                clerks.add((Clerk) user);
            }
        }

        return clerks;
    }

    // allows the manager to register new clerk accounts
    public void addClerk(Manager manager, String enteredPin,
            String username, String password, String clerkPin) {

        // requires manager authorization before registering a new account
        if (manager == null || !manager.isAuthorized(enteredPin)) {
            throw new SecurityException("Invalid manager PIN.");
        }

        // ensures that usernames are unique across all registered accounts
        if (findUser(username) != null) {
            throw new IllegalArgumentException("Username already exists.");
        }

        // reuses the credential validation inherited from the User constructor
        Clerk clerk = new Clerk(username, password, clerkPin);

        // saves the new account so the clerk can log in even after restarting the application
        users.add(clerk);
        saveData();
    }

    // provides initial manager and clerk accounts when setting up the system
    public void initializeUsers() {
        if (!users.isEmpty()) {
            return;
        }

        Manager manager = new Manager("justine", "pass123", "654321");
        Clerk clerk1 = new Clerk("pam", "pass143", "123456");
        Clerk clerk2 = new Clerk("sai", "pass234", "234567");
        Clerk clerk3 = new Clerk("steeven", "pass345", "345678");

        users.add(manager);
        users.add(clerk1);
        users.add(clerk2);
        users.add(clerk3);

        saveData();
    }
    
    // serializes the list of registered accounts to retain user data across sessions
    public void saveData() {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(fileName))) {

            out.writeObject(users);

        } catch (IOException e) {
            throw new UncheckedIOException("Cannot save the users file: " + fileName, e);
        }
    }

    // loads previously saved accounts when the application starts
    public void loadData() {
        File file = new File(fileName);

        // initializes default accounts if the system has no existing users file
        if (!file.exists()) {
            initializeUsers();
            return;
        }

        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(file))) {

            // reconstructs the list of user objects from the saved file
            ArrayList<User> savedUsers = (ArrayList<User>) in.readObject();

            // replaces the current list to prevent duplicate accounts when loading
            users.clear();
            users.addAll(savedUsers);

        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read the users file: " + fileName, e);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Cannot load the saved user accounts.", e);
        }
    }
}