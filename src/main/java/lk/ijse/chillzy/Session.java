package lk.ijse.chillzy;


public final class Session {

    private static int employeeId = -1;
    private static String name;
    private static String role;
    private static String status;

    private Session() {}

  
    public static void start(int employeeId, String name, String role, String status) {
        Session.employeeId = employeeId;
        Session.name = name;
        Session.role = role;
        Session.status = status;
    }

    
    public static void clear() {
        employeeId = -1;
        name = null;
        role = null;
        status = null;
    }

    public static boolean isLoggedIn() {
        return employeeId != -1;
    }

    public static int getEmployeeId() { return employeeId; }
    public static String getName() { return name; }
    public static String getRole() { return role; }
    public static String getStatus() { return status; }
}