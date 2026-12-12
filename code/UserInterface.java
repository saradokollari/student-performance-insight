import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.nio.file.Path;
import java.util.List;

public class UserInterface {
    private final SystemController controller;
    final JPanel panel = new JPanel(new BorderLayout(16,16));
    final JTextField hours = new JTextField(), attendance = new JTextField(), age = new JTextField();
    final JTextField support = new JTextField("50",6);
    private final JComboBox<String> internet = choices(List.of("yes","no"));
    private final JComboBox<String> activities = choices(List.of("yes","no"));
    private final JComboBox<String> travel = choices(PreprocessingRules.TRAVEL);
    private final JComboBox<String> method = choices(PreprocessingRules.METHODS);
    private final JComboBox<String> school = choices(PreprocessingRules.SCHOOLS);
    private final JComboBox<String> parent = choices(PreprocessingRules.EDUCATION);
    private final JComboBox<String> gender = choices(PreprocessingRules.GENDERS);
    final JButton predict = new JButton("Estimate performance");
    final JButton compare = new JButton("Compare students");
    final JButton search = new JButton("Find patterns");
    final JLabel result = new JLabel("Enter your profile");
    final JLabel message = new JLabel(" ");
    final JTable table = new JTable();

    private static JComboBox<String> choices(List<String> values) {
        var box = new JComboBox<>(values.toArray(String[]::new));
        box.setSelectedIndex(-1);
        return box;
    }

    private static String selected(JComboBox<String> box) {
        return (String) box.getSelectedItem();
    }

    private static Boolean yes(JComboBox<String> box) {
        return box.getSelectedIndex() < 0 ? null : box.getSelectedIndex() == 0;
    }

    private static Double number(JTextField field) {
        try {
            return Double.valueOf(field.getText().strip());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Profile readProfile() {
        Integer years = null;
        try {
            years = Integer.valueOf(age.getText().strip());
        } catch (NumberFormatException e) {
            // The controller gives the age-specific validation message.
        }
        return new Profile(number(hours), number(attendance), yes(internet), selected(travel),
            yes(activities), selected(method), years, selected(school), selected(parent), selected(gender));
    }

    private void reset() {
        controller.clear();
        result.setText("Enter your profile");
        compare.setEnabled(false);
        search.setEnabled(false);
        table.setModel(new DefaultTableModel());
        message.setText(" ");
    }

    private void action(Runnable task) {
        message.setText(" ");
        table.setModel(new DefaultTableModel());
        try {
            task.run();
        } catch (IllegalArgumentException | IllegalStateException | UnsupportedOperationException e) {
            message.setText(e.getMessage());
        }
    }

    private static String percent(Double value) {
        return value == null ? "No records" : String.format("%.2f%%", value);
    }

    UserInterface(SystemController controller, boolean preview) {
        this.controller = controller;
        panel.setBorder(BorderFactory.createEmptyBorder(22,24,22,24));
        panel.setBackground(new Color(244,248,248));
        var title = new JLabel(preview ? "Student insights   /   PREVIEW  -  sample results only" : "Student insights");
        title.setFont(new Font("SansSerif",Font.BOLD,22));
        title.setForeground(new Color(14,67,77));
        panel.add(title,BorderLayout.NORTH);
        var form = new JPanel(new GridLayout(0,2,8,9));
        String[] names = {"Study hours (0.5 to 8)","Attendance (%)","Internet access","Travel time",
            "Extracurriculars","Study method","Age (14 to 19)","School type","Parent education","Gender"};
        JComponent[] inputs = {hours,attendance,internet,travel,activities,method,age,school,parent,gender};
        var changes = new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { reset(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { reset(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { reset(); }
        };
        for (int i = 0; i < inputs.length; i++) {
            var label = new JLabel(names[i]);
            label.setLabelFor(inputs[i]);
            form.add(label);
            form.add(inputs[i]);
            if (inputs[i] instanceof JTextField field) field.getDocument().addDocumentListener(changes);
            if (inputs[i] instanceof JComboBox<?> box) box.addActionListener(e -> reset());
        }
        var left = new JPanel(new BorderLayout(0,14));
        left.add(form);
        left.add(predict,BorderLayout.SOUTH);
        panel.add(left,BorderLayout.WEST);
        var right = new JPanel(new BorderLayout(8,12));
        result.setFont(new Font("SansSerif",Font.BOLD,25));
        result.setForeground(new Color(0,107,94));
        var actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.add(compare);
        actions.add(new JLabel("Min. support (%)"));
        actions.add(support);
        actions.add(search);
        var top = new JPanel(new BorderLayout());
        top.add(result);
        top.add(actions,BorderLayout.SOUTH);
        right.add(top,BorderLayout.NORTH);
        table.setRowHeight(30);
        table.setDefaultEditor(Object.class,null);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        right.add(new JScrollPane(table));
        panel.add(right);
        panel.add(message,BorderLayout.SOUTH);
        predict.addActionListener(e -> {
            reset();
            action(() -> {
                Category prediction = controller.requestPrediction(readProfile());
                result.setText("Estimated performance: " + prediction);
                compare.setEnabled(prediction != Category.HIGH);
                search.setEnabled(true);
                if (!compare.isEnabled()) message.setText("No higher performance category is available.");
            });
        });
        compare.addActionListener(e -> action(() -> {
            var model = new DefaultTableModel(new String[]{"Student","Category","Distance","Differences"},0);
            for (var m : controller.requestComparison())
                model.addRow(new Object[]{m.student().studentId(),m.student().observedCategory(),
                    String.format("%.6f",m.distance()),m.differences()});
            showRows(model,3,"No higher-performing students are available for comparison.");
        }));
        search.addActionListener(e -> action(() -> {
            var model = new DefaultTableModel(new String[]{"Matching characteristics","Low","Medium","High"},0);
            for (var p : controller.requestPatterns(number(support)))
                model.addRow(new Object[]{p.items(),percent(p.low()),percent(p.medium()),percent(p.high())});
            showRows(model,0,"No combinations meet this minimum support. Try a lower percentage.");
        }));
        reset();
        if (preview) {
            hours.setText("2");
            attendance.setText("90");
            age.setText("16");
            for (var box : List.of(internet,travel,method,school,gender)) box.setSelectedIndex(0);
            activities.setSelectedIndex(1);
            parent.setSelectedIndex(3);
        }
    }

    private void showRows(DefaultTableModel model, int wide, String empty) {
        table.setModel(model);
        for (int i=0; i<4; i++) table.getColumnModel().getColumn(i).setPreferredWidth(i == wide ? 350 : 95);
        if (model.getRowCount() == 0) message.setText(empty);
    }

    public static void open(SystemController controller, boolean preview) {
        var frame = new JFrame("Student Performance Insight System");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(new UserInterface(controller,preview).panel);
        frame.setSize(1140,620);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    public static void main(String[] args) throws Exception {
        var data = new DatasetManager();
        data.prepareDataset(Path.of("data","Student_Performance.csv"));
        var model = TrainingWorkflow.load(Path.of("out","student.model"));
        SwingUtilities.invokeLater(() -> open(new SystemController(data,model::predict),false));
    }
}
