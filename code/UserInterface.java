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
        result.setText("");
        summary.setVisible(false);
        hint.setText("Enter all ten fields to explore your results.");
        section.setText("Your results");
        pages.show(content,"help");
        compare.setEnabled(false);
        search.setEnabled(false);
        table.setModel(new DefaultTableModel());
        compare.setSelected(false);
        search.setSelected(false);
        message.setText(" ");
    }

    private void action(Runnable task) {
        compare.setSelected(false);
        search.setSelected(false);
        message.setText(" ");
        table.setModel(new DefaultTableModel());
        try {
            task.run();
        } catch (IllegalArgumentException | IllegalStateException | UnsupportedOperationException e) {
            section.setText("Your results");
            summary.setVisible(false);
            pages.show(content,result.getText().isEmpty() ? "help" : "estimate");
            message.setText(e.getMessage());
        }
    }

    private static String percent(Double value) {
        return value == null ? "No records" : String.format("%.2f%%", value);
    }

    private static final Color NIGHT = new Color(0x10162c), CARD = new Color(0x202945),
        FIELD = new Color(0x323e61), TEXT = new Color(0xf8f9ff), MUTED = new Color(0xc1cbe5),
        PEACH = new Color(0xffbd87);
    private static final String FACE = System.getProperty("os.name").startsWith("Windows") ? "Segoe UI" : "SansSerif";
    private final CardLayout pages = new CardLayout();
    private final JPanel content = new JPanel(pages);
    private final JLabel summary = label("",14,true,PEACH);
    private final JLabel nextStep = label("",14,false,MUTED);
    private final JLabel[] levels = new JLabel[3];
    private final JLabel hint = new JLabel();
    private final JScrollPane scroll = new JScrollPane(table);
    private final JLabel section = new JLabel("Your results");

    private static void style(JComponent item, int size, boolean bold, Color color) {
        item.setFont(new Font(FACE,bold ? Font.BOLD : Font.PLAIN,size));
        item.setForeground(color);
    }

    private static JLabel label(String text, int size, boolean bold, Color color) {
        var l = new JLabel(text);
        style(l,size,bold,color);
        return l;
    }

    private static JPanel layout(LayoutManager manager) {
        var p = new JPanel(manager);
        p.setOpaque(false);
        return p;
    }

    private static void inset(JComponent c,int y,int x) {
        c.setBorder(BorderFactory.createEmptyBorder(y,x,y,x));
    }

    private static JPanel card(LayoutManager manager) {
        var p = new JPanel(manager) {
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                var a = (Graphics2D)g.create();
                a.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                a.setColor(CARD);
                a.fillRoundRect(0,0,getWidth(),getHeight(),28,28);
                a.dispose();
            }
        };
        p.setOpaque(false);
        inset(p,20,22);
        return p;
    }

    private static void button(JButton b, boolean primary) {
        b.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
            public void paint(Graphics g,JComponent c) {
                var a=(Graphics2D)g.create();
                a.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                boolean active = primary || b.isSelected();
                Color fill = active ? PEACH : FIELD;
                if (b.getModel().isPressed()) fill=fill.darker();
                else if (b.getModel().isRollover()) fill=active ? new Color(0xffd1a8) : new Color(0x485982);
                a.setColor(b.isEnabled()?fill:new Color(0x2a3452));
                a.fillRoundRect(0,0,c.getWidth(),c.getHeight(),16,16);
                if (!active && b.isEnabled()) {
                    a.setColor(PEACH);
                    a.drawRoundRect(0,0,c.getWidth()-1,c.getHeight()-1,16,16);
                }
                if (b.hasFocus()) {
                    a.setColor(active ? NIGHT : PEACH);
                    a.drawRoundRect(3,3,c.getWidth()-7,c.getHeight()-7,12,12);
                }
                super.paint(a,c);
                a.dispose();
            }
            protected void paintText(Graphics g, AbstractButton item, Rectangle rect,String s) {
                g.setColor(item.isEnabled()?(item.isSelected()?NIGHT:item.getForeground()):new Color(0xa6b2cf));
                g.drawString(s,rect.x,rect.y+g.getFontMetrics().getAscent());
            }
        });
        style(b,primary?15:13,true,primary?NIGHT:TEXT);
        b.setOpaque(false);
        b.setContentAreaFilled(false);
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        inset(b,11,14);
    }

    private static void field(JComponent input) {
        style(input,14,false,TEXT);
        input.setBackground(FIELD);
        if (input instanceof JTextField f) {
            f.setCaretColor(TEXT);
            f.setSelectionColor(new Color(0x54699b));
            f.setSelectedTextColor(TEXT);
            inset(f,5,10);
        } else if(input instanceof JComboBox<?> box) {
            box.setUI(new javax.swing.plaf.basic.BasicComboBoxUI(){
                { squareButton=false; }
                protected JButton createArrowButton() {
                    var arrow=new JButton(){
                        protected void paintComponent(Graphics g) {
                            var a=(Graphics2D)g.create();
                            // Clear the entire arrow button before painting the chevron.
                            a.setColor(FIELD);
                            a.fillRect(0,0,getWidth(),getHeight());
                            a.translate(getWidth()/2,getHeight()/2);
                            a.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                            a.setColor(MUTED);
                            a.setStroke(new BasicStroke(2f));
                            a.drawPolyline(new int[]{-5,0,5},new int[]{-2,3,-2},3);
                            a.dispose();
                        }
                    };
                    arrow.setPreferredSize(new Dimension(30,30));
                    arrow.setBorder(BorderFactory.createEmptyBorder());
                    return arrow;
                }
                public void paintCurrentValueBackground(Graphics g,Rectangle r,boolean focus) {
                    g.setColor(FIELD);
                    g.fillRect(r.x,r.y,r.width,r.height);
                }
            });
            box.setRenderer(new DefaultListCellRenderer(){
                public Component getListCellRendererComponent(JList<?> list,Object v,int row,boolean selected,boolean focus) {
                    super.getListCellRendererComponent(list,v,row,selected,focus);
                    String s=v==null?"Select":v.toString();
                    setText(s.equals("phd")?"PhD":Character.toUpperCase(s.charAt(0))+s.substring(1));
                    setBackground(selected?new Color(0x50618d):FIELD);
                    setForeground(v==null?MUTED:TEXT);
                    inset(this,4,9);
                    return this;
                }
            });
        }
        var border=input.getBorder();
        input.addFocusListener(new java.awt.event.FocusAdapter(){
            public void focusGained(java.awt.event.FocusEvent e) {
                input.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(PEACH),border));
            }
            public void focusLost(java.awt.event.FocusEvent e) {input.setBorder(border);}
        });
    }

    // Scalable dusk skyline. All coordinates use the same 720 by 165 design space.
    private static JPanel campus() {
        var banner=new JPanel(new BorderLayout()) {
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                var a=(Graphics2D)g.create();
                a.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                a.scale(getWidth()/720.0,getHeight()/165.0);
                a.clip(new java.awt.geom.RoundRectangle2D.Double(0,0,720,165,30,30));
                a.setPaint(new GradientPaint(0,0,new Color(0x50598c),0,135,new Color(0xffba99)));
                a.fillRect(0,0,720,165);
                var random=new java.util.Random(6);
                a.setColor(new Color(255,240,216,175));
                for(int i=0;i<42;i++) a.fillOval(random.nextInt(720),random.nextInt(66),2,2);
                a.setColor(new Color(255,219,162,55));
                a.fillOval(447,29,103,103);
                a.setColor(new Color(0xffdfae));
                a.fillOval(459,41,79,79);
                for(int j=0;j<3;j++) {
                    a.setColor(new Color(new int[]{0x77759b,0x555983,0x393f68}[j]));
                    var ridge=new Polygon();
                    ridge.addPoint(0,170);
                    for(int x=0;x<=740;x+=20)
                        ridge.addPoint(x,(int)(95+j*19+14*Math.sin(x*.035+j)+random.nextInt(12)));
                    ridge.addPoint(740,170);
                    a.fillPolygon(ridge);
                }
                Color ink=new Color(0x1b2546);
                a.setColor(ink);
                a.fillRect(482,123,217,48);
                a.fillPolygon(new int[]{470,498,680,704},new int[]{124,104,104,124},4);
                a.fillRect(569,67,46,90);
                a.fillRect(565,66,54,6);
                a.fillPolygon(new int[]{565,592,619},new int[]{66,25,66},3);
                a.fillRect(591,14,2,15);
                a.fillPolygon(new int[]{592,609,592},new int[]{14,18,22},3);
                a.setColor(PEACH);
                a.fillOval(581,78,22,22);
                a.setColor(ink);
                a.drawLine(592,89,592,81);
                a.drawLine(592,89,598,92);
                for(int x=496;x<690;x+=15) for(int y=129;y<160;y+=18){
                    a.setColor(random.nextBoolean()?PEACH:new Color(0x515980));
                    a.fillRoundRect(x,y,6,11,5,5);
                }
                a.setColor(new Color(0x141e39));
                for(int x : new int[]{381,410,431,450,469,683,705,721}) {
                    int h=35+random.nextInt(57);
                    for(int j=0;j<3;j++){
                        int y=165-h+j*h/5,w=12+j*5;
                        a.fillPolygon(new int[]{x-w,x,x+w},new int[]{y+h/2,y,y+h/2},3);
                    }
                    a.fillRect(x-2,150,4,16);
                }
                a.setPaint(new GradientPaint(216,0,CARD,488,0,new Color(32,41,69,0)));
                a.fillRect(0,0,500,165);
                a.dispose();
            }
        };
        banner.setOpaque(false);
        banner.setPreferredSize(new Dimension(650,156));
        inset(banner,26,26);
        return banner;
    }

    UserInterface(SystemController controller, boolean preview) {
        this.controller=controller;
        inset(panel,20,24);
        panel.setBackground(NIGHT);
        var header=layout(new BorderLayout());
        header.add(label("Student insights",25,true,TEXT));
        header.add(label(preview?"PREVIEW   /   Sample results only":"Academic performance explorer",14,false,MUTED),BorderLayout.EAST);
        panel.add(header,BorderLayout.NORTH);

        var left=card(new BorderLayout(0,15));
        left.setPreferredSize(new Dimension(386,548));
        left.add(label("Student profile",20,true,TEXT),BorderLayout.NORTH);
        var form=layout(new GridLayout(5,2,14,12));
        String[] names={"Study hours (0.5–8)","Attendance (%)","Study method","Travel time",
            "Internet access","Extracurriculars","School type","Parent education","Age (14–19)","Gender"};
        JComponent[] inputs={hours,attendance,method,travel,internet,activities,school,parent,age,gender};
        var changes = new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { reset(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { reset(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { reset(); }
        };
        for(int i=0;i<inputs.length;i++){
            var item=layout(new BorderLayout(0,6));
            var caption=label(names[i],13,true,MUTED);
            caption.setLabelFor(inputs[i]);
            item.add(caption,BorderLayout.NORTH);
            field(inputs[i]);
            item.add(inputs[i]);
            form.add(item);
            if(inputs[i] instanceof JTextField f) f.getDocument().addDocumentListener(changes);
            if(inputs[i] instanceof JComboBox<?> b) b.addActionListener(e->reset());
        }
        left.add(form);
        button(predict,true);
        left.add(predict,BorderLayout.SOUTH);
        panel.add(left,BorderLayout.WEST);

        var right=layout(new BorderLayout(0,16));
        var hero=campus();
        hero.add(label("STUDENT  PROFILE",12,true,PEACH),BorderLayout.NORTH);
        hero.add(label("Academic performance",24,true,TEXT));
        style(hint,13,false,TEXT);
        hero.add(hint,BorderLayout.SOUTH);
        right.add(hero,BorderLayout.NORTH);
        var body=card(new BorderLayout(0,12));
        var top=layout(new BorderLayout(0,13));
        style(section,18,true,TEXT);
        var heading=layout(new BorderLayout());
        heading.add(section);
        heading.add(summary,BorderLayout.EAST);
        top.add(heading,BorderLayout.NORTH);
        var actions=layout(new FlowLayout(FlowLayout.LEFT,0,0));
        button(compare,false);
        button(search,false);
        actions.add(compare);
        actions.add(Box.createHorizontalStrut(20));
        actions.add(label("Min. support (%)  ",13,false,MUTED));
        support.setColumns(4);
        field(support);
        support.setHorizontalAlignment(JTextField.CENTER);
        support.setToolTipText("Minimum percentage matching a pattern in at least one performance group.");
        actions.add(support);
        actions.add(Box.createHorizontalStrut(10));
        actions.add(search);
        top.add(actions);
        body.add(top,BorderLayout.NORTH);
        table.setDefaultEditor(Object.class,null);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        style(table,13,false,TEXT);
        table.setBackground(CARD);
        table.setSelectionBackground(new Color(0x465984));
        table.setSelectionForeground(TEXT);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0,1));
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setResizingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0,34));
        table.getTableHeader().setDefaultRenderer((t,v,s,f,r,c)->{
            var l=label(v.toString(),12,true,PEACH);
            l.setOpaque(true);
            l.setBackground(NIGHT);
            inset(l,4,8);
            return l;
        });
        table.setDefaultRenderer(Object.class,(t,v,s,f,r,c)->{
            String value=String.valueOf(v).replace(" -> "," → ");
            if (t.convertColumnIndexToModel(c)==3 && value.contains(" → ")) {
                var pane=new JTextPane();
                pane.setEditable(false);
                pane.setFont(t.getFont());
                pane.setForeground(TEXT);
                pane.setBackground(s?t.getSelectionBackground():r%2==0?FIELD:new Color(0x283353));
                pane.setText(value);
                var gold=new javax.swing.text.SimpleAttributeSet();
                javax.swing.text.StyleConstants.setForeground(gold,PEACH);
                javax.swing.text.StyleConstants.setBold(gold,true);
                var match=java.util.regex.Pattern.compile(": ([^;]+?) → ").matcher(value);
                while(match.find()) pane.getStyledDocument().setCharacterAttributes(
                    match.start(1),match.end(1)-match.start(1),gold,false);
                inset(pane,7,8);
                return pane;
            }
            var cell=new JTextArea(value);
            cell.setFont(t.getFont());
            cell.setLineWrap(true);
            cell.setWrapStyleWord(true);
            cell.setForeground(TEXT);
            cell.setBackground(s?t.getSelectionBackground():r%2==0?FIELD:new Color(0x283353));
            inset(cell,7,8);
            return cell;
        });
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setViewportBorder(null);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(10,0));
        scroll.getVerticalScrollBar().setUI(new javax.swing.plaf.basic.BasicScrollBarUI(){
            protected void configureScrollBarColors(){thumbColor=new Color(0x7483a7);trackColor=CARD;}
            protected JButton createDecreaseButton(int dir){return zeroButton();}
            protected JButton createIncreaseButton(int dir){return zeroButton();}
            private JButton zeroButton(){var b=new JButton();b.setPreferredSize(new Dimension());return b;}
        });
        scroll.getViewport().setBackground(CARD);
        scroll.getViewport().addComponentListener(new java.awt.event.ComponentAdapter(){
            public void componentResized(java.awt.event.ComponentEvent e){sizeRows();}
        });
        content.setOpaque(false);
        var intro=layout(new GridBagLayout());
        var instructions=layout(new GridLayout(0,1,0,9));
        instructions.add(label("Explore your estimate",18,true,TEXT));
        instructions.add(label("01    Complete all ten fields and estimate your performance.",13,false,MUTED));
        instructions.add(label("02    Compare your profile with higher-performing students.",13,false,MUTED));
        instructions.add(label("03    Find patterns shared by students in each group.",13,false,MUTED));
        intro.add(instructions);
        content.add(intro,"help");
        content.add(scroll,"rows");

        var reveal=layout(new GridBagLayout());
        var stack=layout(new BorderLayout(0,14));
        var title=label("ESTIMATED  PERFORMANCE",13,true,MUTED);
        title.setHorizontalAlignment(SwingConstants.CENTER);
        stack.add(title,BorderLayout.NORTH);
        style(result,46,true,PEACH);
        result.setHorizontalAlignment(SwingConstants.CENTER);
        stack.add(result);
        var details=layout(new BorderLayout(0,18));
        var scale=layout(new GridLayout(1,3,6,0));
        for(Category category:Category.values()){
            var item=label(switch(category){
                case LOW -> "Low";
                case MEDIUM -> "Medium";
                case HIGH -> "High";
            },13,true,TEXT);
            levels[category.ordinal()]=item;
            item.setOpaque(true);
            item.setHorizontalAlignment(SwingConstants.CENTER);
            inset(item,7,12);
            scale.add(item);
        }
        details.add(scale,BorderLayout.NORTH);
        nextStep.setHorizontalAlignment(SwingConstants.CENTER);
        details.add(nextStep);
        stack.add(details,BorderLayout.SOUTH);
        reveal.add(stack);
        content.add(reveal,"estimate");
        content.add(scroll,"rows");
        body.add(content);
        style(message,13,false,PEACH);
        body.add(message,BorderLayout.SOUTH);
        right.add(body);
        panel.add(right);
        predict.addActionListener(e -> {
            reset();
            action(() -> {
                Category prediction = controller.requestPrediction(readProfile());
                result.setText(prediction.name());
                summary.setText("Your estimate: " + prediction);
                hint.setText("Edit your profile to try another estimate.");
                for(int i=0;i<levels.length;i++){
                    boolean active=i==prediction.ordinal();
                    levels[i].setBackground(active ? PEACH : FIELD);
                    levels[i].setForeground(active ? NIGHT : MUTED);
                }
                nextStep.setText(prediction==Category.HIGH
                    ? "Select Find patterns to see how your profile compares across groups."
                    : "Compare similar students or explore patterns in your profile.");
                pages.show(content,"estimate");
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
        boolean comparisons=wide==3;
        compare.setSelected(comparisons);
        search.setSelected(!comparisons);
        summary.setVisible(true);
        section.setText(comparisons ? "Similar students" : "Matching patterns");
        message.setText(model.getRowCount()==0 ? empty : comparisons ?
            "Your values appear first in gold. Smaller distances mean closer matches." :
            "Each percentage is the share of that group matching the entire combination.");
        pages.show(content,"rows");
        scroll.getViewport().setViewPosition(new Point());
        sizeRows();
        SwingUtilities.invokeLater(this::sizeRows);
    }

    private void sizeRows() {
        if(table.getColumnCount()!=4) return;
        boolean comparison=table.getColumnName(0).equals("Student");
        int width=Math.max(545,scroll.getViewport().getWidth());
        int[] sizes=comparison ? new int[]{76,98,93,width-267} : new int[]{width-261,87,87,87};
        for(int i=0;i<4;i++){
            var col=table.getColumnModel().getColumn(i);
            col.setPreferredWidth(sizes[i]);
            col.setWidth(sizes[i]);
        }
        int wide=comparison?3:0;
        for(int r=0;r<table.getRowCount();r++){
            Component cell=table.prepareRenderer(table.getCellRenderer(r,wide),r,wide);
            cell.setSize(sizes[wide],Short.MAX_VALUE);
            table.setRowHeight(r,Math.max(37,cell.getPreferredSize().height+2));
        }
    }

    public static void open(SystemController controller, boolean preview) {
        var frame = new JFrame("Student Performance Insight System");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        var ui=new UserInterface(controller,preview);
        ui.panel.setPreferredSize(new Dimension(1080,640));
        var viewport=new JScrollPane(ui.panel);
        viewport.setBorder(null);
        viewport.getVerticalScrollBar().setUnitIncrement(20);
        frame.setContentPane(viewport);
        var screen=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        frame.setSize(Math.min(1220,screen.width),Math.min(760,screen.height));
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
