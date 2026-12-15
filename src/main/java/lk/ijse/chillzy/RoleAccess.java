package lk.ijse.chillzy;


public final class RoleAccess {

    public static final String OWNER = "Owner";
    public static final String MANAGER = "Manager";
    public static final String EMPLOYEE = "Employee";
    public static final String CASHIER = "Cashier";

    private RoleAccess() {}

    
    public static boolean canAccess(String role, String screen) {
        if (role == null || screen == null) {
            return false;
        }
        switch (screen) {
            case "Dashboard":
            case "Customer":
            case "Product":
            case "Order":
            case "Payment":
            case "Service Request":
                return true;
            case "Category":
            case "Supplier":
            case "Inventory":
            case "Supplier Delivery":
            case "Settings":
                return isOwnerOrManager(role);
            case "Return / Exchange":
                return !CASHIER.equals(role);
            case "Employee":
                return OWNER.equals(role);
            default:
                return false;
        }
    }

    
    public static boolean canDelete(String role) {
        return isOwnerOrManager(role);
    }

    
    public static boolean canApproveEmployees(String role) {
        return OWNER.equals(role);
    }

    
    public static boolean isReadOnlyProduct(String role) {
        return EMPLOYEE.equals(role) || CASHIER.equals(role);
    }

    private static boolean isOwnerOrManager(String role) {
        return OWNER.equals(role) || MANAGER.equals(role);
    }
}