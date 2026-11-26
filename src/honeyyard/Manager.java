package honeyyard;

// has full access to store records and is authorized to manage products and inventory
public class Manager extends User {

    private static final long serialVersionUID = 1L;

    public Manager(String username, String password, String pin) {
        super(username, password, pin);
    }
}