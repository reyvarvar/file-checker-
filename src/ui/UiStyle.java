package ui;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.metal.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;

public final class UiStyle {
    public static final Color BG = new Color(0x1E1E2E), PANEL = new Color(0x2A2A3C), FIELD = new Color(0x313145),
            BLUE = new Color(0x89B4FA), GREEN = new Color(0xA6E3A1), RED = new Color(0xF38BA8),
            PEACH = new Color(0xFAB387), YELLOW = new Color(0xF9E2AF), INK = new Color(0xCDD6F4);
    private UiStyle() {}
    public static void install() throws UnsupportedLookAndFeelException {
        MetalLookAndFeel.setCurrentTheme(new DefaultMetalTheme() {
            protected ColorUIResource getPrimary1() { return new ColorUIResource(BLUE); }
            protected ColorUIResource getPrimary2() { return new ColorUIResource(FIELD); }
            protected ColorUIResource getPrimary3() { return new ColorUIResource(FIELD); }
            protected ColorUIResource getSecondary1() { return new ColorUIResource(FIELD); }
            protected ColorUIResource getSecondary2() { return new ColorUIResource(FIELD); }
            protected ColorUIResource getSecondary3() { return new ColorUIResource(PANEL); }
            protected ColorUIResource getWhite() { return new ColorUIResource(BG); }
            protected ColorUIResource getBlack() { return new ColorUIResource(INK); }
        });
        UIManager.setLookAndFeel(new MetalLookAndFeel());
        for (String key : new String[]{"Panel","Viewport","Table","TextArea","TextField","ComboBox","List","ScrollPane"})
            UIManager.put(key + ".background", key.startsWith("Text") ? FIELD : BG);
        UIManager.put("Table.selectionBackground", FIELD.brighter());
        UIManager.put("Table.selectionForeground", INK);
        UIManager.put("Table.gridColor", PANEL);
        UIManager.put("ProgressBar.foreground", BLUE);
        UIManager.put("ProgressBar.background", FIELD);
    }
    @SuppressWarnings("serial")
    public static final class RoundedButton extends JButton {
        private final Color fill;
        public RoundedButton(String text, Color fill, Runnable action) {
            super(text);
            this.fill = fill;
            setForeground(fill.equals(FIELD) ? INK : BG);
            setContentAreaFilled(false);
            setBorder(new EmptyBorder(9,15,9,15));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addActionListener(e -> SwingUtilities.invokeLater(action));
        }
        protected void paintComponent(Graphics g) {
            Graphics2D canvas = (Graphics2D)g.create();
            canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            canvas.setColor(getModel().isRollover() ? fill.brighter() : fill);
            canvas.fillRoundRect(0,0,getWidth(),getHeight(),14,14);
            canvas.dispose();
            super.paintComponent(g);
        }
    }
    @SuppressWarnings("serial")
    public static final class RoundedPanel extends JPanel {
        public RoundedPanel(LayoutManager layout) { super(layout); setOpaque(false); setBorder(new EmptyBorder(14,16,14,16)); }
        protected void paintComponent(Graphics g) {
            Graphics2D canvas = (Graphics2D)g.create();
            canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            canvas.setColor(PANEL);
            canvas.fillRoundRect(0,0,getWidth(),getHeight(),20,20);
            canvas.dispose();
            super.paintComponent(g);
        }
    }
    public static JButton button(String text, Runnable action) { return new RoundedButton(text, FIELD, action); }
    public static JButton primary(String text, Runnable action) { return new RoundedButton(text, BLUE, action); }
    public static JPanel row(Component... parts) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT,8,5));
        row.setOpaque(false);
        for (Component part : parts) row.add(part);
        return row;
    }
    public static JPanel column(Component... parts) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel,BoxLayout.Y_AXIS));
        for (Component part : parts) panel.add(part);
        return panel;
    }
    public static JTable table(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(31);
        table.setFillsViewportHeight(true);
        table.setShowVerticalLines(false);
        table.getTableHeader().setReorderingAllowed(false);
        return table;
    }
    public static JTextField field(String hint, int columns) {
        return new JTextField(columns) {
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty()) {
                    g.setColor(INK.darker());
                    g.drawString(hint,getInsets().left + 3,(getHeight() + g.getFontMetrics().getAscent()) / 2 - 1);
                }
            }
        };
    }
    public static DefaultTableModel readOnly(String... columns) {
        return new DefaultTableModel(columns,0) {
            public boolean isCellEditable(int row,int col) { return false; }
        };
    }
}
