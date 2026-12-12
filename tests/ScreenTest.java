import javax.swing.SwingUtilities;

public class ScreenTest {
    private static void check(boolean valid, String name) {
        if (!valid) throw new AssertionError(name);
        System.out.println("PASS " + name);
    }

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var ui = new UserInterface(Preview.controller(),true);
            check(!ui.compare.isEnabled(), "Comparison unavailable before prediction");
            ui.predict.doClick();
            check(ui.result.getText().contains("MEDIUM"), "Preview prediction");
            ui.compare.doClick();
            check(ui.table.getValueAt(0,0).equals(4), "Comparison table");
            ui.search.doClick();
            check(ui.table.getRowCount() == 1, "Pattern table");
            ui.support.setText("0");
            ui.search.doClick();
            check(ui.message.getText().contains("support"), "Support validation");
            ui.age.setText("20");
            check(!ui.search.isEnabled() && !ui.compare.isEnabled(), "Profile change clears prediction");
            ui.predict.doClick();
            check(ui.message.getText().contains("Age"), "Age validation");
        });
    }
}
