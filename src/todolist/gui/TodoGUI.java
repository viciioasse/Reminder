package todolist.gui;

import todolist.manager.TaskManager;
import todolist.model.Task;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.time.YearMonth;
import javax.swing.table.TableRowSorter;
import java.util.Map;
import java.util.HashMap;
import java.util.stream.Collectors;

public class TodoGUI extends JFrame {
    private TaskManager manager;
    private DefaultTableModel tableModel;
    private JTable table;
    private int hoverRow = -1;
    private JLabel statusBar;
    private JTextField searchField;
    private JComboBox<String> filterCombo;
    private JLabel statsTotalLabel;
    private JLabel statsDoneLabel;
    private JLabel statsOverdueLabel;

    public TodoGUI() {
        manager = new TaskManager();
        setTitle("TimeTo - Todo List");
        setSize(1000, 700);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        initUI();
        loadTasks();
    }

    private void initUI() {
        tableModel = new DefaultTableModel(new Object[]{"Done", "Title", "Description", "Date", "Time"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                // let 'Done' checkbox (column 0) be editable directly in the table
                return column == 0;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                if (columnIndex == 0) return Boolean.class; // Done -> checkbox
                return String.class;
            }
        };

        table = new JTable(tableModel);
        // give rows a little more breathing room and use a modern system font
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setRowHeight(42);
        // nicer header style — use darker readable text instead of white and slightly taller header
        table.getTableHeader().setBackground(new Color(90, 150, 230));
        table.getTableHeader().setForeground(new Color(12, 30, 60));
        table.getTableHeader().setFont(table.getTableHeader().getFont().deriveFont(Font.BOLD, 13f));
        table.getTableHeader().setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        table.getTableHeader().setPreferredSize(new Dimension(table.getTableHeader().getPreferredSize().width, 46));
        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        // use full-row selection color (previous behavior)
        table.setSelectionBackground(new Color(200, 220, 255));
        table.setSelectionForeground(Color.black);

        // allow editing the boolean 'Done' column directly
        table.setDefaultEditor(Boolean.class, new DefaultCellEditor(new JCheckBox()));
        // nicer table look
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(6, 6));
        table.setFillsViewportHeight(true);

        JScrollPane scroll = new JScrollPane(table);

        // LEFT SIDEBAR (search/filter/buttons/calendar)
        JPanel left = new JPanel();
        left.setLayout(new BorderLayout(8,8));
        left.setBorder(BorderFactory.createEmptyBorder(12,12,12,12));
        // give the left sidebar a subtle very-light-blue background for separation
        left.setOpaque(true);
        left.setBackground(new Color(245, 250, 255));
        left.setPreferredSize(new Dimension(260, getHeight()));

        // Logo placeholder (styled) -- prefer loading from resources (/todolist/gui/resources/logo.png)
        JLabel logo = new JLabel();
        // don't hard-clip the logo — we will compute a scaled size that fits the sidebar while preserving aspect ratio
        logo.setHorizontalAlignment(SwingConstants.CENTER);
        logo.setBorder(BorderFactory.createEmptyBorder(6,6,6,6));
        logo.setHorizontalAlignment(SwingConstants.CENTER);
        logo.setBorder(BorderFactory.createEmptyBorder(6,6,6,6));
        logo.setOpaque(true);
        logo.setBackground(new Color(240, 248, 255));
        // Try to load an image resource first; fall back to text when not present
        java.net.URL logoUrl = getClass().getResource("/todolist/gui/resources/logo.png");
        if (logoUrl != null) {
            ImageIcon icon = new ImageIcon(logoUrl);
            int origW = icon.getIconWidth();
            int origH = icon.getIconHeight();
            // maximum display area for the logo in the header
            int maxW = 140; // leave room in the left panel
            int maxH = 110;
            double scale = 1.0;
            if (origW > 0 && origH > 0) {
                scale = Math.min((double) maxW / origW, (double) maxH / origH);
                if (scale > 1.0) scale = 1.0; // don't upscale
            }
            int newW = Math.max(1, (int) (origW * scale));
            int newH = Math.max(1, (int) (origH * scale));
            Image img = icon.getImage().getScaledInstance(newW, newH, Image.SCALE_SMOOTH);
            logo.setIcon(new ImageIcon(img));
            // size the label to the icon + padding so the image is not clipped
            logo.setPreferredSize(new Dimension(newW + 12, newH + 12));
            logo.setMaximumSize(new Dimension(newW + 12, newH + 12));
        } else {
            logo.setText("<html><div style='font-size:18px; color:#2b6cb0; font-weight:700; text-align:center;'>Time<br/>To</div></html>");
        }

        // header (logo at left, app title + compact search area at right)
        JPanel header = new JPanel(new BorderLayout(8,8));
        header.setOpaque(false);

        // logo to the left — center the logo inside its wrapper so the icon is fully visible
        JPanel logoWrap = new JPanel(new BorderLayout());
        logoWrap.setOpaque(false);
        logoWrap.add(logo, BorderLayout.CENTER);

        // title & small subtitle to the right of logo — neater HTML styling and vertical centering
        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setOpaque(false);
        titlePanel.setAlignmentY(Component.CENTER_ALIGNMENT);

        // Use HTML so we can highlight the 'To' part and control spacing precisely
        // use the app color palette: primary deep blue + accent blue for "To"
        JLabel appTitle = new JLabel("<html><div style='font-weight:800; font-size:18px; color:#0b2545; font-family: Segoe UI, sans-serif;'>Time<span style='color:#2b6cb0;'>To</span></div></html>");
        appTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        appTitle.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 0));

        JLabel subtitle = new JLabel("<html><div style='font-size:11px; color:#6b7580; font-family: Segoe UI, sans-serif;'>Your friendly task helper</div></html>");
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));

        // vertical centering inside header
        titlePanel.add(Box.createVerticalGlue());
        titlePanel.add(appTitle);
        titlePanel.add(Box.createVerticalStrut(4));
        titlePanel.add(subtitle);
        titlePanel.add(Box.createVerticalGlue());

        header.add(logoWrap, BorderLayout.WEST);
        header.add(titlePanel, BorderLayout.CENTER);
        left.add(header, BorderLayout.NORTH);

        searchField = new JTextField();
        // slightly smaller search input for a tighter header
        searchField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        searchField.setAlignmentX(Component.LEFT_ALIGNMENT);
        searchField.addActionListener(e -> applyFilters());

        filterCombo = new JComboBox<>(new String[]{"All", "Pending", "Done"});
        filterCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        filterCombo.setAlignmentX(Component.LEFT_ALIGNMENT);
        filterCombo.addActionListener(e -> applyFilters());

        JPanel centerLeft = new JPanel();
        centerLeft.setLayout(new BoxLayout(centerLeft, BoxLayout.Y_AXIS));
        centerLeft.setOpaque(false);

        // compact search + filter aligned horizontally for a cleaner look
        JPanel searchRow = new JPanel(new BorderLayout(6,6));
        searchRow.setOpaque(false);
        searchField.setPreferredSize(new Dimension(140, 22));
        searchRow.add(searchField, BorderLayout.CENTER);
        filterCombo.setPreferredSize(new Dimension(80, 22));
        searchRow.add(filterCombo, BorderLayout.EAST);
        centerLeft.add(searchRow);
        centerLeft.add(Box.createVerticalStrut(12));

        JPanel leftButtons = new JPanel();
        leftButtons.setLayout(new GridLayout(0, 1, 8, 8));
        leftButtons.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton addBtn = new JButton("Add Task");
        styleSidebarButton(addBtn, new Color(85, 166, 107));
        addBtn.addActionListener(this::onAdd);

        // Only keep Add Task button in sidebar (clean layout)
        styleSidebarButton(addBtn, new Color(196, 227, 255));
        addBtn.setForeground(new Color(15, 40, 70));
        // Add button as a centered card
        JPanel addWrap = new JPanel(new GridBagLayout());
        addWrap.setOpaque(false);
        JButton bigAdd = new JButton("Add Task");
        bigAdd.setPreferredSize(new Dimension(180, 110));
        bigAdd.setFont(bigAdd.getFont().deriveFont(Font.BOLD, 16f));
        bigAdd.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        styleSidebarButton(bigAdd, new Color(216, 245, 255));
        // make the big add tile look like a rounded card
        bigAdd.setBorder(new RoundedBorder(14, new Color(190, 220, 245)));
        bigAdd.setBackground(new Color(225, 245, 255));
        bigAdd.setContentAreaFilled(true);
        bigAdd.setForeground(new Color(12, 30, 60));
        bigAdd.addActionListener(this::onAdd);
        addWrap.add(bigAdd);
        centerLeft.add(addWrap);
        centerLeft.add(Box.createVerticalStrut(12));

        JPanel stats = new JPanel(new GridLayout(1,3,6,6));
        stats.setOpaque(false);
        statsTotalLabel = new JLabel("Total: 0", SwingConstants.CENTER);
        statsTotalLabel.setForeground(new Color(32, 32, 48));
        statsTotalLabel.setOpaque(true);
        statsTotalLabel.setBackground(new Color(237, 249, 255));
        statsTotalLabel.setBorder(new RoundedBorder(8, new Color(200, 230, 245)));
        statsDoneLabel = new JLabel("Done: 0", SwingConstants.CENTER);
        statsDoneLabel.setForeground(new Color(32, 32, 48));
        statsDoneLabel.setOpaque(true);
        statsDoneLabel.setBackground(new Color(244, 255, 244));
        statsDoneLabel.setBorder(new RoundedBorder(8, new Color(200, 230, 220)));
        statsOverdueLabel = new JLabel("Overdue: 0", SwingConstants.CENTER);
        statsOverdueLabel.setForeground(new Color(120, 30, 30));
        statsOverdueLabel.setOpaque(true);
        statsOverdueLabel.setBackground(new Color(255, 242, 242));
        statsOverdueLabel.setBorder(new RoundedBorder(8, new Color(255, 210, 210)));
        stats.add(statsTotalLabel); stats.add(statsDoneLabel); stats.add(statsOverdueLabel);
        centerLeft.add(stats);

        left.add(centerLeft, BorderLayout.CENTER);

        // calendar icon box
        JPanel calBox = new JPanel();
        calBox.setPreferredSize(new Dimension(180, 250));
        calBox.setMaximumSize(new Dimension(180, 200));
        // no frame around calendar image box — keep padding only
        calBox.setBorder(BorderFactory.createEmptyBorder(6,6,6,6));
        calBox.setLayout(new BorderLayout());

        // calendar button; try to load calendar image resource
        JButton calendarBtn = new JButton();
        // look for common calendar image names inside resources (case-sensitive)
        java.net.URL calUrl = getClass().getResource("/todolist/gui/resources/calendar.png");
        if (calUrl == null) calUrl = getClass().getResource("/todolist/gui/resources/CalendarIcon.jpeg");
        if (calUrl == null) calUrl = getClass().getResource("/todolist/gui/resources/calendar.jpg");
        if (calUrl != null) {
            ImageIcon calIcon = new ImageIcon(calUrl);
            Image scaledCal = calIcon.getImage().getScaledInstance(128, 128, Image.SCALE_SMOOTH);
            calendarBtn.setIcon(new ImageIcon(scaledCal));
            calendarBtn.setToolTipText("Open calendar");
        } else {
            calendarBtn.setText("📅");
            calendarBtn.setToolTipText("Open calendar (no resource image found)");
        }
        calendarBtn.setBackground(new Color(240, 248, 255));
        // remove button frame for image-only look
        calendarBtn.setBorder(null);
        calendarBtn.setFont(calendarBtn.getFont().deriveFont(36f));
        calendarBtn.setFocusPainted(false);
        calendarBtn.addActionListener(e -> new CalendarDialog(this, manager.getTasks()).setVisible(true));

        calBox.add(calendarBtn, BorderLayout.CENTER);

        JPanel foot = new JPanel(new BorderLayout());
        foot.setOpaque(false);
        calBox.setOpaque(false);
        foot.add(calBox, BorderLayout.SOUTH);
        left.add(foot, BorderLayout.SOUTH);

        // Put left & center
        JPanel center = new JPanel(new BorderLayout());
        center.add(scroll, BorderLayout.CENTER);

        // add center and left
        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(left, BorderLayout.WEST);
        getContentPane().add(center, BorderLayout.CENTER);

        // bottom status bar
        statusBar = new JLabel(" ");
        statusBar.setFont(statusBar.getFont().deriveFont(Font.BOLD, 12f));
        statusBar.setBackground(new Color(252, 252, 253));
        statusBar.setForeground(new Color(40, 42, 45));
        statusBar.setOpaque(true);
        statusBar.setBorder(BorderFactory.createCompoundBorder(new RoundedBorder(6, new Color(220,220,220)), BorderFactory.createEmptyBorder(6,8,6,8)));
        getContentPane().add(statusBar, BorderLayout.SOUTH);

        // install custom renderers & model listeners
        table.setDefaultRenderer(Object.class, new TodoRowRenderer());
        table.getColumnModel().getColumn(1).setCellRenderer(new TitleRenderer());
        // description should be slightly smaller and muted
        table.getColumnModel().getColumn(2).setCellRenderer(new DescriptionRenderer());
        table.getColumnModel().getColumn(0).setCellRenderer(new CenteredBooleanRenderer());

        // when user toggles the 'Done' checkbox update TaskManager
        table.getModel().addTableModelListener(e -> {
            if (e.getType() == javax.swing.event.TableModelEvent.UPDATE && e.getColumn() == 0) {
                int row = e.getFirstRow();
                Boolean v = (Boolean) table.getModel().getValueAt(row, 0);
                String title = (String) table.getModel().getValueAt(row, 1);
                if (v) manager.markAsFinishedByTitle(title);
                else manager.unmarkAsFinishedByTitle(title);
                updateStatusBar();
            }
        });

        // allow sorting by Date and Time properly
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(tableModel);
        // comparator for Date column (idx 3)
        sorter.setComparator(3, (a, b) -> {
            try { return LocalDate.parse(a.toString()).compareTo(LocalDate.parse(b.toString())); }
            catch (Exception ex) { return a.toString().compareTo(b.toString()); }
        });
        // comparator for Time column (idx 4)
        sorter.setComparator(4, (a, b) -> {
            try { return LocalTime.parse(a.toString()).compareTo(LocalTime.parse(b.toString())); }
            catch (Exception ex) { return a.toString().compareTo(b.toString()); }
        });
        table.setRowSorter(sorter);

        // column widths
        if (table.getColumnModel().getColumnCount() >= 5) {
            table.getColumnModel().getColumn(0).setPreferredWidth(60);
            table.getColumnModel().getColumn(1).setPreferredWidth(240);
            table.getColumnModel().getColumn(2).setPreferredWidth(300);
            table.getColumnModel().getColumn(3).setPreferredWidth(130);
            table.getColumnModel().getColumn(4).setPreferredWidth(80);
        }

        // live filter while typing
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { applyFilters(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { applyFilters(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { applyFilters(); }
        });

        // hover effect: highlight row under mouse
        table.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseMoved(java.awt.event.MouseEvent e) {
                int r = table.rowAtPoint(e.getPoint());
                if (r != hoverRow) {
                    hoverRow = r;
                    table.repaint();
                }
            }
        });
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                hoverRow = -1; table.repaint();
            }
        });

        // double click -> edit
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    onEdit(null);
                }
                if (javax.swing.SwingUtilities.isRightMouseButton(e)) {
                    int r = table.rowAtPoint(e.getPoint());
                    if (r >= 0) table.setRowSelectionInterval(r, r);
                    showContextMenu(e.getX(), e.getY());
                }
            }
        });

        // Make header clearly visible: custom header renderer with tooltip support
        class HeaderRenderer extends DefaultTableCellRenderer {
            HeaderRenderer() {
                setOpaque(true);
                // default to center; we'll set specific alignment per-column in getTableCellRendererComponent
                setOpaque(true);
                setBackground(new Color(235, 244, 254)); // very light header background
                setForeground(new Color(12, 30, 60));
                setFont(getFont().deriveFont(Font.BOLD, 12f));
                // padding + subtle bottom divider to make header look separated and tidy
                setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(215, 225, 235)),
                    BorderFactory.createEmptyBorder(6, 10, 6, 10)));
            }

            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
                // set alignment per column for clearer visual relationship
                if (col == 0) {
                    l.setHorizontalAlignment(SwingConstants.CENTER); // Done
                    l.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));
                } else if (col == 1) {
                    l.setHorizontalAlignment(SwingConstants.LEFT); // Title
                    l.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 6));
                } else if (col == 2) {
                    l.setHorizontalAlignment(SwingConstants.LEFT); // Description
                    l.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
                } else {
                    l.setHorizontalAlignment(SwingConstants.CENTER); // Date / Time
                    l.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
                }
                // basic tooltip for header columns; use friendly display
                if (value != null) l.setToolTipText(value.toString());
                // keep original text (capitalized properly) for clarity
                return l;
            }
        }

        table.getTableHeader().setDefaultRenderer(new HeaderRenderer());
    }

    private void styleSidebarButton(JButton btn, Color color) {
        btn.setBackground(color);
        // pick readable foreground color depending on background brightness
        int brightness = (color.getRed() * 299 + color.getGreen() * 587 + color.getBlue() * 114) / 1000;
        btn.setForeground(brightness > 140 ? new Color(12, 25, 40) : Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        btn.setFont(btn.getFont().deriveFont(Font.BOLD, 13f));
        btn.setPreferredSize(new Dimension(180, 44));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        // hover effect
        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            Color base = color;
            @Override public void mouseEntered(java.awt.event.MouseEvent e) { btn.setBackground(base.darker()); }
            @Override public void mouseExited(java.awt.event.MouseEvent e) { btn.setBackground(base); }
        });
    }

    // custom renderer for table rows (colors, overdue/done)
    private class TodoRowRenderer extends DefaultTableCellRenderer {
        private final Color odd = new Color(250, 250, 255);
        private final Color even = new Color(245, 255, 250);
        private final Color overdue = new Color(255, 235, 235);
        private final Color soon = new Color(255, 249, 230);

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);

            // parse row values
            boolean done = false;
            String dateStr = null;
            try {
                Object doneObj = table.getModel().getValueAt(row, 0);
                if (doneObj instanceof Boolean) done = (Boolean) doneObj;
                Object d = table.getModel().getValueAt(row, 3);
                if (d != null) dateStr = d.toString();
            } catch (Exception ignored) {}

            LocalDate date = null;
            try {
                if (dateStr != null && !dateStr.isEmpty()) date = LocalDate.parse(dateStr);
            } catch (Exception ignored) {}

            boolean isOverdue = date != null && !done && date.isBefore(LocalDate.now());
            boolean isSoon = date != null && !done && (date.equals(LocalDate.now()) || date.isBefore(LocalDate.now().plusDays(3)));

            if (done) {
                // finished tasks: muted gray by default; when selected leave foreground to selection color
                c.setBackground(new Color(235, 235, 235));
                if (!isSelected) c.setForeground(new Color(120, 120, 120));
            } else if (isSelected) {
                c.setForeground(Color.BLACK);
                if (c instanceof JComponent) {
                    ((JComponent) c).setBorder(BorderFactory.createMatteBorder(0, 6, 0, 0, new Color(75, 135, 220)));
                }
            
            } else if (isOverdue) {
                c.setBackground(overdue);
            } else if (isSoon) {
                c.setBackground(soon);
            } else {
                c.setBackground((row % 2 == 0) ? even : odd);
            }

            // apply strike-through formatting to non-checkbox, non-title columns when done
            if (col != 0 && !(col == 1)) {
                if (value != null) {
                    String text = value.toString();
                    if (done) {
                        // when the row is selected, avoid hard-coded color in HTML so label foreground (selection color) is used
                        String prefix = "<html><span style='" + (isSelected ? "text-decoration:line-through; font-weight:600;" : "color:#666; text-decoration:line-through; font-weight:600;") + "'>";
                        String suffix = "</span></html>";
                        ((JLabel)c).setText(prefix + htmlEscape(text) + suffix);
                    } else {
                        ((JLabel)c).setText(htmlEscape(text));
                    }
                } else {
                    ((JLabel)c).setText("");
                }
            }

            // ensure non-selected cells have a subtle empty border (keeps layout aligned)
            if (!isSelected && c instanceof JComponent) {
                ((JComponent) c).setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
            }
            // hover highlight
            if (!isSelected && row == hoverRow) {
                c.setBackground(new Color(230, 245, 255));
            }

            return c;
        }

        private String htmlEscape(String s) {
            return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        }
    }

    // render Title column with strike-through when done
    private class TitleRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
            Object doneObj = table.getModel().getValueAt(row, 0);
            boolean done = doneObj instanceof Boolean && (Boolean) doneObj;

            String title = value == null ? "" : value.toString();
            // When selected we should avoid hard-coded HTML colors so the table's foreground color (selection) takes effect.
            if (done) {
                if (isSelected) {
                    lbl.setText("<html><span style='text-decoration:line-through; font-weight:600; font-size:14pt;'>" + htmlEscape(title) + "</span></html>");
                } else {
                    lbl.setText("<html><span style='color:#777; text-decoration:line-through; font-weight:600; font-size:14pt;'>" + htmlEscape(title) + "</span></html>");
                }
            } else {
                if (isSelected) {
                    lbl.setText("<html><span style='font-weight:700; font-size:14pt;'>" + htmlEscape(title) + "</span></html>");
                } else {
                    lbl.setText("<html><span style='color:#0b2545; font-weight:700; font-size:14pt;'>" + htmlEscape(title) + "</span></html>");
                }
            }
            return lbl;
        }

        private String htmlEscape(String s) {
            return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        }
    }

    // center checkbox for boolean column and make it non-editable
    private class CenteredBooleanRenderer extends DefaultTableCellRenderer {
        private final JCheckBox check = new JCheckBox();

        CenteredBooleanRenderer() {
            check.setHorizontalAlignment(SwingConstants.CENTER);
            check.setOpaque(true);
            check.setEnabled(false);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
            boolean v = false;
            if (value instanceof Boolean) v = (Boolean) value;
            check.setSelected(v);
            if (isSelected) {
                check.setBackground(new Color(200, 220, 255));
            } else {
                check.setBackground(table.getBackground());
            }
            return check;
        }
    }

    // small helper for rounded borders used on cards & badges
    private static class RoundedBorder implements javax.swing.border.Border {
        private final int radius;
        private final Color color;

        RoundedBorder(int radius, Color color) {
            this.radius = radius;
            this.color = color == null ? Color.LIGHT_GRAY : color;
        }

        @Override public Insets getBorderInsets(Component c) { return new Insets(6, 8, 6, 8); }
        @Override public boolean isBorderOpaque() { return false; }
        @Override public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(x + 1, y + 1, width - 3, height - 3, radius, radius);
            g2.dispose();
        }
    }

    // smaller muted renderer for the description column
    private class DescriptionRenderer extends DefaultTableCellRenderer {
        DescriptionRenderer() {
            setOpaque(true);
            setFont(getFont().deriveFont(Font.PLAIN, 12f));
            setForeground(new Color(90, 95, 110));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
            String txt = value == null ? "" : value.toString();
            // keep description to one line with ellipsis subtle visual using HTML
            lbl.setText("<html><span style='font-size:11px; color:#5d6670; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; display:block;'>" + htmlEscape(txt) + "</span></html>");
            return lbl;
        }

        private String htmlEscape(String s) { return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }
    }
    private void loadTasks() {
        tableModel.setRowCount(0);
        List<Task> tasks = manager.getTasks();
        for (Task t : tasks) {
            tableModel.addRow(new Object[]{Boolean.valueOf(t.isDone()), t.getTitle(), t.getDescription(), t.getDate().toString(), t.getTime().toString()});
        }
        applyFilters();
        updateStatusBar();
    }

    private void updateStatusBar() {
        List<Task> tasks = manager.getTasks();
        long total = tasks.size();
        long done = tasks.stream().filter(Task::isDone).count();
        long overdue = tasks.stream().filter(t -> !t.isDone() && t.getDate().isBefore(LocalDate.now())).count();
        statusBar.setText(String.format("Total: %d    Done: %d    Overdue: %d", total, done, overdue));
        if (statsTotalLabel != null) statsTotalLabel.setText("Total: " + total);
        if (statsDoneLabel != null) statsDoneLabel.setText("Done: " + done);
        if (statsOverdueLabel != null) statsOverdueLabel.setText("Overdue: " + overdue);
    }

    private void applyFilters() {
        String q = searchField.getText().trim().toLowerCase();
        String filter = (String) filterCombo.getSelectedItem();

        tableModel.setRowCount(0);
        List<Task> tasks = manager.getTasks();
        for (Task t : tasks) {
            boolean matchesQuery = q.isEmpty() || t.getTitle().toLowerCase().contains(q) || t.getDescription().toLowerCase().contains(q);
            boolean matchesFilter = "All".equals(filter) || ("Done".equals(filter) && t.isDone()) || ("Pending".equals(filter) && !t.isDone());
            if (matchesQuery && matchesFilter) {
                tableModel.addRow(new Object[]{Boolean.valueOf(t.isDone()), t.getTitle(), t.getDescription(), t.getDate().toString(), t.getTime().toString()});
            }
        }
        updateStatusBar();
    }

    private void onAdd(ActionEvent e) {
        TaskDialog dialog = new TaskDialog(this, "Add Task", null);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            try {
                String title = dialog.getTitleText();
                String desc = dialog.getDescriptionText();
                LocalTime time = LocalTime.parse(dialog.getTimeText());
                LocalDate date = LocalDate.parse(dialog.getDateText());
                boolean ok = manager.addTask(title, desc, time, date);
                if (ok) {
                    JOptionPane.showMessageDialog(this, "Task added successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                    loadTasks();
                } else {
                    JOptionPane.showMessageDialog(this, "Failed to add task (duplicate title or invalid).", "Error", JOptionPane.ERROR_MESSAGE);
                }
            } catch (DateTimeParseException ex) {
                JOptionPane.showMessageDialog(this, "Invalid date or time format. Use HH:MM and YYYY-MM-DD.", "Parse Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private String getSelectedTitle() {
        int sel = table.getSelectedRow();
        if (sel == -1) return null;
        return (String) tableModel.getValueAt(sel, 1);
    }

    private void highlightTasksByDate(LocalDate date) {
        // ensure full list is shown first
        searchField.setText("");
        filterCombo.setSelectedItem("All");
        loadTasks();

        // collect indices to select
        List<Integer> toSelect = new java.util.ArrayList<>();
            for (int r = 0; r < tableModel.getRowCount(); r++) {
            String dateStr = (String) tableModel.getValueAt(r, 3);
            if (dateStr.equals(date.toString())) {
                toSelect.add(r);
            }
        }
        if (toSelect.isEmpty()) return;

        int first = toSelect.get(0);
        table.clearSelection();
        for (int idx : toSelect) {
            table.addRowSelectionInterval(idx, idx);
        }
        // scroll to first
        table.scrollRectToVisible(table.getCellRect(first, 0, true));
    }

    private void onEdit(ActionEvent e) {
        String title = getSelectedTitle();
        if (title == null) {
            JOptionPane.showMessageDialog(this, "Please select a task to edit.", "No selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // populate fields from currently selected row
        int sel = table.getSelectedRow();
        if (sel == -1) return;
        String curTitle = (String) tableModel.getValueAt(sel, 1);
        String curDesc = (String) tableModel.getValueAt(sel, 2);
        String curDate = (String) tableModel.getValueAt(sel, 3);
        String curTime = (String) tableModel.getValueAt(sel, 4);

        TaskDialog dialog = new TaskDialog(this, "Edit Task", new TaskData(curTitle, curDesc, curTime, curDate));
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            try {
                boolean didSomething = false;
                String newTitle = dialog.getTitleText();
                String newDesc = dialog.getDescriptionText();
                String timeText = dialog.getTimeText();
                String dateText = dialog.getDateText();
                if (!newTitle.isEmpty() && !newTitle.equalsIgnoreCase(title)) {
                    if (!manager.editTaskTitle(title, newTitle)) {
                        JOptionPane.showMessageDialog(this, "Cannot change title - duplicate exists.", "Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    title = newTitle;
                    didSomething = true;
                }
                if (!newDesc.equals(curDesc)) {
                    manager.editTaskDescription(title, newDesc);
                    didSomething = true;
                }
                if (!timeText.isEmpty() && !timeText.equals(curTime)) {
                    LocalTime time = LocalTime.parse(timeText);
                    manager.editTaskTime(title, time);
                    didSomething = true;
                }
                if (!dateText.isEmpty() && !dateText.equals(curDate)) {
                    LocalDate date = LocalDate.parse(dateText);
                    manager.editTaskDate(title, date);
                    didSomething = true;
                }
                if (didSomething) {
                    JOptionPane.showMessageDialog(this, "Task updated.", "Success", JOptionPane.INFORMATION_MESSAGE);
                    loadTasks();
                }
            } catch (DateTimeParseException ex) {
                JOptionPane.showMessageDialog(this, "Invalid date or time format.", "Parse Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void onDelete(ActionEvent e) {
        String title = getSelectedTitle();
        if (title == null) {
            JOptionPane.showMessageDialog(this, "Please select a task to delete.", "No selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int result = JOptionPane.showConfirmDialog(this, "Delete task '" + title + "'?","Delete", JOptionPane.YES_NO_OPTION);
        if (result == JOptionPane.YES_OPTION) {
            boolean ok = manager.deleteTaskByTitle(title);
            if (ok) {
                JOptionPane.showMessageDialog(this, "Task deleted.", "Success", JOptionPane.INFORMATION_MESSAGE);
                loadTasks();
            } else {
                JOptionPane.showMessageDialog(this, "Failed to delete task.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void onMarkDone(ActionEvent e) {
        String title = getSelectedTitle();
        if (title == null) {
            JOptionPane.showMessageDialog(this, "Please select a task to mark done.", "No selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        // toggle
        int sel = table.getSelectedRow();
        if (sel == -1) return;
        Boolean cur = (Boolean) tableModel.getValueAt(sel, 0);
        boolean ok;
        if (cur != null && cur.booleanValue()) ok = manager.unmarkAsFinishedByTitle(title);
        else ok = manager.markAsFinishedByTitle(title);
        if (ok) {
            JOptionPane.showMessageDialog(this, "Task marked as finished.", "Success", JOptionPane.INFORMATION_MESSAGE);
            loadTasks();
        } else {
            JOptionPane.showMessageDialog(this, "Failed to mark task.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showContextMenu(int x, int y) {
        int sel = table.getSelectedRow();
        if (sel == -1) return;
        JPopupMenu menu = new JPopupMenu();
        JMenuItem edit = new JMenuItem("Edit");
        edit.addActionListener(ev -> onEdit(null));
        JMenuItem del = new JMenuItem("Delete");
        del.addActionListener(ev -> onDelete(null));
        // Only show Edit and Delete in right-click menu (simpler / cleaner UI)
        menu.add(edit);
        menu.add(del);
        menu.show(table, x, y);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            TodoGUI gui = new TodoGUI();
            gui.setVisible(true);
        });
    }

    // Calendar dialog showing counts per date and allow selection
    private static class CalendarDialog extends JDialog {
        private YearMonth currentMonth;
        private JPanel body;
        private JLabel monthLabel;
        private final List<Task> tasks;
        private final TodoGUI parent;

        CalendarDialog(TodoGUI parent, List<Task> tasks) {
            super(parent, "Calendar", true);
            this.parent = parent;
            this.tasks = tasks;
            this.currentMonth = YearMonth.now();
            setSize(480, 420);
            setLocationRelativeTo(parent);
            initUI();
            refresh();
        }

        private void initUI() {
            setLayout(new BorderLayout());
            JPanel header = new JPanel(new BorderLayout());
            JButton prev = new JButton("<");
            prev.addActionListener(e -> { currentMonth = currentMonth.minusMonths(1); refresh(); });
            JButton next = new JButton(">");
            next.addActionListener(e -> { currentMonth = currentMonth.plusMonths(1); refresh(); });
            monthLabel = new JLabel("", SwingConstants.CENTER);
            header.add(prev, BorderLayout.WEST);
            header.add(monthLabel, BorderLayout.CENTER);
            header.add(next, BorderLayout.EAST);
            // place header and day-of-week row at the top
            JPanel topPanel = new JPanel(new BorderLayout());
            topPanel.add(header, BorderLayout.NORTH);

            // day-of-week header (placed above grid)
            JPanel dow = new JPanel(new GridLayout(1, 7));
            dow.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
            String[] names = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
            for (String n : names) {
                JLabel l = new JLabel(n, SwingConstants.CENTER);
                l.setOpaque(true);
                l.setBackground(new Color(245, 245, 245));
                l.setForeground(new Color(60, 60, 60));
                l.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(220, 220, 220)));
                dow.add(l);
            }
            topPanel.add(dow, BorderLayout.SOUTH);
            add(topPanel, BorderLayout.NORTH);

            body = new JPanel(new GridLayout(0, 7));
            add(body, BorderLayout.CENTER);
        }

        private void refresh() {
            monthLabel.setText(currentMonth.getMonth().toString() + " " + currentMonth.getYear());
            body.removeAll();

            YearMonth ym = currentMonth;
            LocalDate first = ym.atDay(1);
            int firstDayIdx = first.getDayOfWeek().getValue() % 7; // convert Mon(1)-Sun(7) -> 1..6,0
            int length = ym.lengthOfMonth();

            // group tasks by date
            Map<LocalDate, List<Task>> grouped = tasks.stream().collect(Collectors.groupingBy(Task::getDate));

            // add empty cells for offset
            for (int i = 0; i < firstDayIdx; i++) {
                body.add(new JLabel(""));
            }

            for (int d = 1; d <= length; d++) {
                LocalDate dt = ym.atDay(d);
                final List<Task> foundList = grouped.getOrDefault(dt, java.util.Collections.emptyList());
                final long c = foundList.size();
                JPanel cell = new JPanel(new BorderLayout());
                cell.setBorder(new RoundedBorder(8, new Color(210,210,210)));

                JLabel day = new JLabel(String.valueOf(d));
                day.setHorizontalAlignment(SwingConstants.LEFT);
                day.setBorder(BorderFactory.createEmptyBorder(3,6,3,3));
                cell.add(day, BorderLayout.NORTH);

                if (c > 0) {
                    long pending = foundList.stream().filter(t -> !t.isDone()).count();
                    Color badgeColor = pending == 0 ? new Color(88, 180, 120) : (pending == c ? new Color(255, 120, 90) : new Color(255, 177, 66));
                    JLabel badge = new JLabel(String.valueOf(c), SwingConstants.CENTER);
                    badge.setOpaque(true);
                    badge.setBackground(badgeColor);
                    badge.setForeground(Color.WHITE);
                    badge.setBorder(BorderFactory.createEmptyBorder(4,6,4,6));
                    badge.setHorizontalAlignment(SwingConstants.RIGHT);
                    badge.setToolTipText(String.format("%d task(s) — %d pending, %d done", c, pending, c - pending));
                    cell.add(badge, BorderLayout.SOUTH);
                    StringBuilder sb = new StringBuilder();
                    for (Task t : foundList) sb.append(t.getTitle()).append(" (" + t.getTime() + ")\n");
                    cell.setToolTipText(sb.toString());
                }

                // click handler
                cell.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                cell.addMouseListener(new java.awt.event.MouseAdapter() {
                    @Override
                    public void mouseClicked(java.awt.event.MouseEvent e) {
                        if (c > 0) {
                            // use the grouped list for details
                            List<Task> found = foundList;
                            StringBuilder sb = new StringBuilder();
                            for (Task t : found) sb.append("- ").append(t.getTitle()).append(" (" + t.getTime() + ")\n");
                            JOptionPane.showMessageDialog(CalendarDialog.this, String.format("There are %d task(s) on %s:\n\n%s", found.size(), dt.toString(), sb.toString()), "Tasks on " + dt.toString(), JOptionPane.INFORMATION_MESSAGE);
                            // highlight in parent table
                            parent.highlightTasksByDate(dt);
                        } else {
                            JOptionPane.showMessageDialog(CalendarDialog.this, "No tasks on " + dt.toString());
                        }
                    }
                });

                // highlight today
                if (dt.equals(LocalDate.now())) {
                    cell.setBackground(new Color(220, 235, 255));
                    cell.setBorder(new RoundedBorder(8, new Color(80, 130, 230)));
                } else {
                    cell.setBackground(new Color(250,250,255));
                }
                body.add(cell);
            }

            // fill remaining cells to keep grid shape
            int totalCells = firstDayIdx + length;
            int remainder = (7 - (totalCells % 7)) % 7;
            for (int i = 0; i < remainder; i++) body.add(new JLabel(""));

            body.revalidate();
            body.repaint();
        }
    }

    // lightweight holder for dialog initial values
    private static class TaskData {
        final String title, description, time, date;
        TaskData(String title, String description, String time, String date) {
            this.title = title == null ? "" : title;
            this.description = description == null ? "" : description;
            this.time = time == null ? "HH:MM" : time;
            this.date = date == null ? "YYYY-MM-DD" : date;
        }
    }

    // Reusable Add/Edit dialog with a clean layout
    private static class TaskDialog extends JDialog {
        private final JTextField titleField = new JTextField();
        private final JTextField descField = new JTextField();
        private final JTextField timeField = new JTextField();
        private final JTextField dateField = new JTextField();
        private boolean saved = false;

        TaskDialog(Window owner, String title, TaskData initial) {
            super(owner, title, ModalityType.APPLICATION_MODAL);
            if (initial != null) {
                titleField.setText(initial.title);
                descField.setText(initial.description);
                timeField.setText(initial.time);
                dateField.setText(initial.date);
            } else {
                timeField.setText("HH:MM");
                dateField.setText("YYYY-MM-DD");
            }

            initUI();
            pack();
            setResizable(false);
            setLocationRelativeTo(owner);
        }

        private void initUI() {
            JPanel content = new JPanel(new BorderLayout(12,12));
            content.setBorder(BorderFactory.createEmptyBorder(12,12,12,12));

            JLabel titleLabel = new JLabel(getTitle());
            titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 16f));
            content.add(titleLabel, BorderLayout.NORTH);

            JPanel fields = new JPanel(new GridBagLayout());
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(6,6,6,6);
            gbc.anchor = GridBagConstraints.WEST;

            gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0; gbc.fill = GridBagConstraints.NONE;
            fields.add(new JLabel("Title:"), gbc);
            gbc.gridx = 1; gbc.weightx = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
            fields.add(titleField, gbc);

            gbc.gridy = 1; gbc.gridx = 0; gbc.weightx = 0; gbc.fill = GridBagConstraints.NONE;
            fields.add(new JLabel("Description:"), gbc);
            gbc.gridx = 1; gbc.weightx = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
            fields.add(descField, gbc);

            gbc.gridy = 2; gbc.gridx = 0; gbc.weightx = 0; gbc.fill = GridBagConstraints.NONE;
            fields.add(new JLabel("Time (HH:MM):"), gbc);
            gbc.gridx = 1; gbc.weightx = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
            fields.add(timeField, gbc);

            gbc.gridy = 3; gbc.gridx = 0; gbc.weightx = 0; gbc.fill = GridBagConstraints.NONE;
            fields.add(new JLabel("Date (YYYY-MM-DD):"), gbc);
            gbc.gridx = 1; gbc.weightx = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
            fields.add(dateField, gbc);

            content.add(fields, BorderLayout.CENTER);

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            JButton ok = new JButton("OK");
            JButton cancel = new JButton("Cancel");
            ok.setPreferredSize(new Dimension(90, 32));
            cancel.setPreferredSize(new Dimension(90, 32));
            actions.add(cancel);
            actions.add(ok);
            content.add(actions, BorderLayout.SOUTH);

            // keyboard shortcuts
            ok.addActionListener(e -> onOk());
            cancel.addActionListener(e -> onCancel());
            getRootPane().setDefaultButton(ok);

            // escape to cancel
            getRootPane().registerKeyboardAction(e -> onCancel(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);

            setContentPane(content);
        }

        private void onOk() {
            if (titleField.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter a title.", "Validation", JOptionPane.WARNING_MESSAGE);
                titleField.requestFocusInWindow();
                return;
            }
            saved = true;
            setVisible(false);
            dispose();
        }

        private void onCancel() {
            saved = false;
            setVisible(false);
            dispose();
        }

        boolean isSaved() { return saved; }
        String getTitleText() { return titleField.getText().trim(); }
        String getDescriptionText() { return descField.getText().trim(); }
        String getTimeText() { return timeField.getText().trim(); }
        String getDateText() { return dateField.getText().trim(); }
    }
}
