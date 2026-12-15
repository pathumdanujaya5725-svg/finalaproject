package lk.ijse.chillzy;

import java.net.URL;
import java.util.prefs.Preferences;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.Region;

// App එක පුරාම dark/light mode.
// CSS (dark.css) + සෑම node එකකටම inline style දීමෙන් CSS priority problem එක මගහරිනවා.
public final class ThemeManager {

    private static final String PREF_KEY = "darkMode";
    private static final String DARK_CLASS = "dark-mode";
    private static final String DARK_CSS = "/css/dark.css";
    private static final String ORIG_KEY = "theme.originalStyle";

    private static final String BG_DARK = "#1b1f1e";
    private static final String CARD_DARK = "#2a2f2e";
    private static final String TEXT_DARK = "#e6ecea";
    private static final String HEAD_DARK = "#7fd6be";
    private static final String BORDER_DARK = "#3d4644";
    private static final String MUTED_DARK = "#8a9592";

    // මේ classes වල තියෙන nodes වල background වෙනස් නොකරයි (CSS වලින් dark වෙනවා)
    private static final String[] SKIP_BG_CLASSES = {
        "sidebar", "sidebar-scroll", "header-bar", "stat-card", "chart-box", "table-box"
    };
    // මේ classes වල labels වල color වෙනස් නොකරයි (CSS වලින් හැඩගස්වලා තියෙනවා)
    private static final String[] KEEP_TEXT_CLASSES = {
        "stat-value", "section-title", "page-title", "status-label"
    };

    private ThemeManager() {}

    public static boolean isDark() {
        return prefs().getBoolean(PREF_KEY, false);
    }

    public static void setDark(boolean dark) {
        prefs().putBoolean(PREF_KEY, dark);
    }

    // mainPane (scene root) එකට theme එක apply කරනවා
    public static void applyTheme(Parent root) {
        if (root == null) {
            return;
        }
        boolean dark = isDark();

        if (dark) {
            if (!root.getStyleClass().contains(DARK_CLASS)) {
                root.getStyleClass().add(DARK_CLASS);
            }
        } else {
            root.getStyleClass().remove(DARK_CLASS);
        }

        URL cssUrl = ThemeManager.class.getResource(DARK_CSS);
        if (cssUrl == null) {
            System.err.println("Dark theme css not found: " + DARK_CSS);
        } else {
            String css = cssUrl.toExternalForm();
            if (dark) {
                if (!root.getStylesheets().contains(css)) {
                    root.getStylesheets().add(css);
                }
            } else {
                root.getStylesheets().remove(css);
            }
        }

        apply(root, dark);
    }

    // Node tree එක recursive ව walk කරලා inline styles මාරු කරනවා.
    // Light/dark දෙකටම safe: original style එක save කරලා dark වලින් පස්සේ ආපහු දානවා.
    public static void apply(Node node, boolean dark) {
        if (node == null) {
            return;
        }
        // Buttons වල පාට CSS වලින් තියෙනවා, ඒවාට දෙන්නේ නැහැ
        if (node instanceof ButtonBase) {
            return;
        }

        restoreOrDarken(node, dark);

        if (node instanceof ScrollPane) {
            apply(((ScrollPane) node).getContent(), dark);
        }
        if (node instanceof Parent) {
            for (Node child : ((Parent) node).getChildrenUnmodifiable()) {
                apply(child, dark);
            }
        }
    }

    private static void restoreOrDarken(Node node, boolean dark) {
        Object saved = node.getProperties().get(ORIG_KEY);

        if (!dark) {
            if (saved != null) {
                node.setStyle((String) saved);
                node.getProperties().remove(ORIG_KEY);
            }
            return;
        }

        if (saved == null) {
            String orig = node.getStyle() == null ? "" : node.getStyle();
            node.getProperties().put(ORIG_KEY, orig);
            String darkStyle = darkStyleFor(node, orig);
            if (darkStyle != null && !darkStyle.equals(orig)) {
                node.setStyle(darkStyle);
            }
        }
    }

    private static String darkStyleFor(Node node, String orig) {
        // Labels: text color
        if (node instanceof Label) {
            if (hasAnyClass(node, KEEP_TEXT_CLASSES)) {
                return null;
            }
            String base = orig.replaceAll("-fx-text-fill:\\s*[^;]+;?", "").trim();
            String color = orig.contains("#0B3B33") ? HEAD_DARK : TEXT_DARK;
            return join(base, "-fx-text-fill: " + color + ";");
        }

        // Input fields, combo boxes, tables, lists: background + text
        if (node instanceof TextInputControl || node instanceof ComboBoxBase
                || node instanceof TableView || node instanceof ListView) {
            return join(orig, "-fx-background-color: " + CARD_DARK + ";"
                    + " -fx-control-inner-background: " + CARD_DARK + ";"
                    + " -fx-text-fill: " + TEXT_DARK + ";"
                    + " -fx-prompt-text-fill: " + MUTED_DARK + ";"
                    + " -fx-border-color: " + BORDER_DARK + ";");
        }

        // Layout containers (page background, cards)
        if (node instanceof Region) {
            if (hasAnyClass(node, SKIP_BG_CLASSES)) {
                return null;
            }
            if (orig.contains("white")) {
                return orig.replace("white", CARD_DARK);
            }
            if (orig.contains("#e9e4df")) {
                return orig.replace("#e9e4df", BG_DARK);
            }
            if (node instanceof ScrollPane) {
                return join(orig, "-fx-background: " + BG_DARK + "; -fx-background-color: " + BG_DARK + ";");
            }
            return join(orig, "-fx-background-color: " + BG_DARK + ";");
        }

        return null;
    }

    private static boolean hasAnyClass(Node node, String[] classes) {
        for (String c : classes) {
            if (node.getStyleClass().contains(c)) {
                return true;
            }
        }
        return false;
    }

    private static String join(String a, String b) {
        if (a == null || a.trim().isEmpty()) {
            return b;
        }
        String t = a.trim();
        return t.endsWith(";") ? t + " " + b : t + "; " + b;
    }

    private static Preferences prefs() {
        return Preferences.userNodeForPackage(ThemeManager.class);
    }
}