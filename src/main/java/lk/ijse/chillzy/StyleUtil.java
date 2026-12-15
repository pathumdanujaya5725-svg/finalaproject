package lk.ijse.chillzy;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Control;
import javafx.scene.control.Label;

import java.net.URL;

public final class StyleUtil {

    private StyleUtil() {}


    public static void attach(Parent root, String screenCss) {
        if (root == null) return;
        addStylesheet(root, "/css/style.css");
        if (screenCss != null) {
            addStylesheet(root, "/css/" + screenCss);
        }
    }

    
    public static void apply(Parent root, String screenCss, String pageClass) {
        attach(root, screenCss);
        addClass(root, pageClass);
    }

    
    public static void decorate(Node content, String pageClass) {
        if (content == null) return;
        addClass(content, pageClass);
        walk(content, false);
    }

    public static void addClass(Node node, String styleClass) {
        if (node == null || styleClass == null) return;
        if (!node.getStyleClass().contains(styleClass)) {
            node.getStyleClass().add(styleClass);
        }
    }

    
    private static boolean walk(Node node, boolean titleDone) {
        if (node instanceof Button) {
            Button b = (Button) node;
            addClass(b, "btn");
            String t = b.getText() == null ? "" : b.getText().toLowerCase();
            if (t.contains("delete") || t.contains("remove")) {
                addClass(b, "btn-danger");
            } else if (t.contains("save") || t.contains("update") || t.contains("add")) {
                addClass(b, "btn-primary");
            } else {
                addClass(b, "btn-muted");
            }
            return titleDone;
        }

        if (node instanceof Label && !titleDone) {
            addClass(node, "page-title");
            return true;
        }


        if (node instanceof Parent && !(node instanceof Control)) {
            for (Node child : ((Parent) node).getChildrenUnmodifiable()) {
                titleDone = walk(child, titleDone);
            }
        }
        return titleDone;
    }

    private static void addStylesheet(Parent root, String path) {
        URL url = StyleUtil.class.getResource(path);
        if (url == null) {
            System.err.println("CSS file not found: " + path);
            return;
        }
        String s = url.toExternalForm();
        if (!root.getStylesheets().contains(s)) {
            root.getStylesheets().add(s);
        }
    }
}