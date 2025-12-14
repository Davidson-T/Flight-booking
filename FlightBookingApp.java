package project;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.Vector;


public class FlightBookingApp extends JFrame {
  
    private static final String DB_URL = "jdbc:mysql://localhost:3306/java training?useSSL=false&serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASS = "";
    

    private Connection conn;
    private JTable flightsTable;
    private DefaultTableModel flightsModel;

    public FlightBookingApp() {
        setTitle("Flight Booking Application");
        setSize(900, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        connectDatabase();
        
        initComponents();
        loadAllFlights();
    }

    private void connectDatabase() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Database connection failed: " + e.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }

   
    private void initComponents() {
        JPanel topPanel = new JPanel(new BorderLayout());

        flightsModel = new DefaultTableModel(new String[]{"Flight ID", "Flight Name", "Ticket Fare", "Available Tickets"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        flightsTable = new JTable(flightsModel);
        flightsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane tableScroll = new JScrollPane(flightsTable);

        topPanel.add(tableScroll, BorderLayout.CENTER);

        JPanel controls = new JPanel();

        JButton refreshBtn = new JButton("Refresh");
        refreshBtn.addActionListener(e -> loadAllFlights());

        JButton searchBtn = new JButton("Search by Flight ID");
        searchBtn.addActionListener(e -> searchByFlightID());

        JButton viewAvailableBtn = new JButton("View Available Flights");
        viewAvailableBtn.addActionListener(e -> loadAvailableFlights());

        JButton viewPriceBtn = new JButton("View Price");
        viewPriceBtn.addActionListener(e -> viewSelectedFlightPrice());

        JButton bookBtn = new JButton("Book Ticket");
        bookBtn.addActionListener(e -> openBookingDialog());

        JButton viewBookingsBtn = new JButton("View Bookings");
        viewBookingsBtn.addActionListener(e -> showBookingsWindow());

        JButton cancelBtn = new JButton("Cancel Booking");
        cancelBtn.addActionListener(e -> cancelBookingDialog());

        controls.add(refreshBtn);
        controls.add(searchBtn);
        controls.add(viewAvailableBtn);
        controls.add(viewPriceBtn);
        controls.add(bookBtn);
        controls.add(viewBookingsBtn);
        controls.add(cancelBtn);

        add(topPanel, BorderLayout.CENTER);
        add(controls, BorderLayout.SOUTH);
    }

    private void loadAllFlights() {
        flightsModel.setRowCount(0);
        String q = "SELECT flightID, flightName, ticketFare, availableTickets FROM flights ORDER BY flightID";
        try (PreparedStatement pst = conn.prepareStatement(q); ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                flightsModel.addRow(new Object[]{rs.getInt("flightID"), rs.getString("flightName"), rs.getDouble("ticketFare"), rs.getInt("availableTickets")});
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading flights: " + e.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadAvailableFlights() {
        flightsModel.setRowCount(0);
        String q = "SELECT flightID, flightName, ticketFare, availableTickets FROM flights WHERE availableTickets > 0 ORDER BY flightID";
        try (PreparedStatement pst = conn.prepareStatement(q); ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                flightsModel.addRow(new Object[]{rs.getInt("flightID"), rs.getString("flightName"), rs.getDouble("ticketFare"), rs.getInt("availableTickets")});
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading available flights: " + e.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void searchByFlightID() {
        String idStr = JOptionPane.showInputDialog(this, "Enter Flight ID:");
        if (idStr == null || idStr.trim().isEmpty()) return;
        int id;
        try { id = Integer.parseInt(idStr.trim()); } catch (NumberFormatException ex) { JOptionPane.showMessageDialog(this, "Invalid ID"); return; }

        flightsModel.setRowCount(0);
        String q = "SELECT flightID, flightName, ticketFare, availableTickets FROM flights WHERE flightID = ?";
        try (PreparedStatement pst = conn.prepareStatement(q)) {
            pst.setInt(1, id);
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    flightsModel.addRow(new Object[]{rs.getInt("flightID"), rs.getString("flightName"), rs.getDouble("ticketFare"), rs.getInt("availableTickets")});
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error searching flight: " + e.getMessage(), "DB Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void viewSelectedFlightPrice() {
        int row = flightsTable.getSelectedRow();
        if (row == -1) { JOptionPane.showMessageDialog(this, "Select a flight first"); return; }
        Object val = flightsModel.getValueAt(row, 2); // ticketFare
        JOptionPane.showMessageDialog(this, "Ticket price: " + val);
    }

    private void openBookingDialog() {
        int row = flightsTable.getSelectedRow();
        Integer selectedFlightId = null;
        if (row != -1) selectedFlightId = (Integer) flightsModel.getValueAt(row, 0);

        JPanel p = new JPanel(new GridLayout(0,2,6,6));
        JTextField flightIdField = new JTextField(selectedFlightId != null ? selectedFlightId.toString() : "");
        JTextField passengerField = new JTextField();
        JTextField startField = new JTextField();
        JTextField endField = new JTextField();
        JTextField qtyField = new JTextField("1");

        p.add(new JLabel("Flight ID:")); p.add(flightIdField);
        p.add(new JLabel("Passenger Name:")); p.add(passengerField);
        p.add(new JLabel("Start Point:")); p.add(startField);
        p.add(new JLabel("End Point:")); p.add(endField);
        p.add(new JLabel("Quantity:")); p.add(qtyField);

        int result = JOptionPane.showConfirmDialog(this, p, "Book Ticket", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;

        try {
            int flightID = Integer.parseInt(flightIdField.getText().trim());
            String passenger = passengerField.getText().trim();
            String start = startField.getText().trim();
            String end = endField.getText().trim();
            int qty = Integer.parseInt(qtyField.getText().trim());

            if (passenger.isEmpty() || start.isEmpty() || end.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please fill all fields");
                return;
            }
            if (qty <= 0) { JOptionPane.showMessageDialog(this, "Quantity must be > 0"); return; }

            // check availability and fare
            String sel = "SELECT ticketFare, availableTickets FROM flights WHERE flightID = ?";
            try (PreparedStatement pst = conn.prepareStatement(sel)) {
                pst.setInt(1, flightID);
                try (ResultSet rs = pst.executeQuery()) {
                    if (!rs.next()) { JOptionPane.showMessageDialog(this, "Flight not found"); return; }
                    double fare = rs.getDouble("ticketFare");
                    int available = rs.getInt("availableTickets");
                    if (available < qty) { JOptionPane.showMessageDialog(this, "Not enough tickets available. Available: " + available); return; }

                    double total = fare * qty;
                    // insert booking
                    String ins = "INSERT INTO bookings (flightID, passengerName, startPoint, endPoint, qty, totalPrice) VALUES (?,?,?,?,?,?)";
                    try (PreparedStatement ip = conn.prepareStatement(ins, Statement.RETURN_GENERATED_KEYS)) {
                        ip.setInt(1, flightID);
                        ip.setString(2, passenger);
                        ip.setString(3, start);
                        ip.setString(4, end);
                        ip.setInt(5, qty);
                        ip.setDouble(6, total);
                        int affected = ip.executeUpdate();
                        if (affected == 0) { JOptionPane.showMessageDialog(this, "Booking failed"); return; }
                        try (ResultSet gk = ip.getGeneratedKeys()) {
                            if (gk.next()) {
                                int bookingID = gk.getInt(1);
                                // update available tickets
                                String upd = "UPDATE flights SET availableTickets = availableTickets - ? WHERE flightID = ?";
                                try (PreparedStatement up = conn.prepareStatement(upd)) {
                                    up.setInt(1, qty);
                                    up.setInt(2, flightID);
                                    up.executeUpdate();
                                }
                                JOptionPane.showMessageDialog(this, "Booked successfully. Booking ID: " + bookingID + "\nTotal: " + total);
                                loadAllFlights();
                            }
                        }
                    }
                }
            }
        } catch (NumberFormatException nfe) {
            JOptionPane.showMessageDialog(this, "Invalid number: " + nfe.getMessage());
        } catch (SQLException sqe) {
            sqe.printStackTrace();
            JOptionPane.showMessageDialog(this, "Database error: " + sqe.getMessage());
        }
    }

    private void showBookingsWindow() {
        JDialog d = new JDialog(this, "Bookings", true);
        d.setSize(700,400);
        d.setLocationRelativeTo(this);

        DefaultTableModel bm = new DefaultTableModel(new String[]{"Booking ID","Flight ID","Passenger","Start","End","Qty","Total","Time"}, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        JTable bt = new JTable(bm);
        try (PreparedStatement pst = conn.prepareStatement("SELECT bookingID, flightID, passengerName, startPoint, endPoint, qty, totalPrice, bookingTime FROM bookings ORDER BY bookingTime DESC"); ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                bm.addRow(new Object[]{rs.getInt("bookingID"), rs.getInt("flightID"), rs.getString("passengerName"), rs.getString("startPoint"), rs.getString("endPoint"), rs.getInt("qty"), rs.getDouble("totalPrice"), rs.getTimestamp("bookingTime")});
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading bookings: " + e.getMessage());
        }

        d.add(new JScrollPane(bt), BorderLayout.CENTER);

        JButton close = new JButton("Close"); close.addActionListener(ev -> d.dispose());
        JPanel p = new JPanel(); p.add(close);
        d.add(p, BorderLayout.SOUTH);

        d.setVisible(true);
    }

    private void cancelBookingDialog() {
        String idStr = JOptionPane.showInputDialog(this, "Enter Booking ID to cancel:");
        if (idStr == null || idStr.trim().isEmpty()) return;
        int bid;
        try { bid = Integer.parseInt(idStr.trim()); } catch (NumberFormatException ex) { JOptionPane.showMessageDialog(this, "Invalid ID"); return; }

        // fetch booking details
        String sel = "SELECT flightID, qty FROM bookings WHERE bookingID = ?";
        try (PreparedStatement pst = conn.prepareStatement(sel)) {
            pst.setInt(1, bid);
            try (ResultSet rs = pst.executeQuery()) {
                if (!rs.next()) { JOptionPane.showMessageDialog(this, "Booking not found"); return; }
                int flightID = rs.getInt("flightID");
                int qty = rs.getInt("qty");

                int confirm = JOptionPane.showConfirmDialog(this, "Cancel booking " + bid + " for flight " + flightID + " (qty=" + qty + ")?", "Confirm", JOptionPane.YES_NO_OPTION);
                if (confirm != JOptionPane.YES_OPTION) return;

                conn.setAutoCommit(false);
                try {
                    String del = "DELETE FROM bookings WHERE bookingID = ?";
                    try (PreparedStatement dp = conn.prepareStatement(del)) {
                        dp.setInt(1, bid);
                        dp.executeUpdate();
                    }
                    String upd = "UPDATE flights SET availableTickets = availableTickets + ? WHERE flightID = ?";
                    try (PreparedStatement up = conn.prepareStatement(upd)) {
                        up.setInt(1, qty);
                        up.setInt(2, flightID);
                        up.executeUpdate();
                    }
                    conn.commit();
                    JOptionPane.showMessageDialog(this, "Booking cancelled");
                    loadAllFlights();
                } catch (SQLException e) {
                    conn.rollback();
                    throw e;
                } finally {
                    conn.setAutoCommit(true);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error cancelling booking: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FlightBookingApp app = new FlightBookingApp();
            app.setVisible(true);
        });
    }
}
