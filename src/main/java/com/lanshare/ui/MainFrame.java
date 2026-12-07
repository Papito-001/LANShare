
/*
 * LANShare desktop interface.
 *
 * MainFrame is responsible for building the Swing window, presenting discovered
 * devices and transfer information, collecting user choices, and connecting
 * GUI actions to the networking classes. The actual UDP discovery and TCP file
 * transfer work is delegated to DeviceDiscovery and GuiFileReceiver.
 */
package com.lanshare.ui;

// Networking model and service classes used by this interface.
import com.lanshare.network.Device;
import com.lanshare.network.DeviceDiscovery;
import com.lanshare.network.DeviceListener;

// Swing supplies the window, panels, labels, buttons, lists, dialogs, and other GUI controls.
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileSystemView;
// AWT supplies layout managers, dimensions, colours, fonts, and event-related classes.
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/*
 * The main application window. Extending JFrame makes this class a top-level
 * Swing window. 'final' prevents another class from subclassing MainFrame.
 */
public final class MainFrame extends JFrame {

    /*
     * Represents one incoming file request while the receiver waits for the
     * user's decision. The request data is kept together in one object so the
     * list in the GUI can display it and the receiver thread can await approval.
     */
    private static final class IncomingRequest {
        private final String sender;
        private final String fileName;
        private final long size;
        // Completes with true when accepted or false when rejected/expired.
        // CompletableFuture lets the GUI thread make the decision while the
        // receiver's worker thread waits for that decision.
        // A one-shot asynchronous answer shared between the GUI and receiver thread.
        private final CompletableFuture<Boolean> decision = new CompletableFuture<>();

        // Save the sender identity, incoming filename, and announced file size.
        private IncomingRequest(String sender, String fileName, long size) {
            this.sender = sender;
            this.fileName = fileName;
            this.size = size;
        }
    }

    // Shared colour constants keep the application's visual theme consistent.
    private static final Color BACKGROUND = AppTheme.BACKGROUND;
    private static final Color NAVY = AppTheme.TEXT;
    private static final Color BLUE = AppTheme.PRIMARY;
    private static final Color MUTED = AppTheme.MUTED;
    private static final Color WARN_TEXT = new Color(139, 91, 13);
    private static final Color WARN_BG = new Color(255, 243, 220);

    // CardLayout switches between the four page panels without opening new windows.
    private final CardLayout pages = new CardLayout();
    private final JPanel pageHost = new JPanel(pages);
    private final JLabel pageTitle = new JLabel();
    private final AppTheme.Pill connectionBadge = new AppTheme.Pill();
    private final JLabel selectedFile = new JLabel("No file selected");

    // Display the default Downloads destination in the Settings page.
    private final JLabel folderValue = new JLabel(
            Path.of(System.getProperty("user.home"), "Downloads").toString()
    );

    // List models hold changing data shown by Swing lists. The device model is
    // shared by both device lists so both views display the same discovered peers.
    // Human-readable outgoing transfer entries shown in the Transfers page.
    private final DefaultListModel<String> outgoingModel = new DefaultListModel<>();
    // Pending incoming requests shown in the Transfers page.
    private final DefaultListModel<IncomingRequest> incomingModel = new DefaultListModel<>();
    // Shared data model: deviceList and overviewDeviceList both observe this model.
    private final DefaultListModel<Device> deviceModel = new DefaultListModel<>();

    // Controls for selecting a peer and displaying devices, incoming requests,
    // counters, transfer progress, and recent activity.
    private final JComboBox<Device> peerPicker = new JComboBox<>();
    private final JList<Device> deviceList = new JList<>(deviceModel);
    // The Overview and Devices page intentionally share the same device model.
    private final JList<Device> overviewDeviceList = new JList<>(deviceModel);
    private final JList<IncomingRequest> incomingList = new JList<>(incomingModel);

    private final JLabel deviceCount = new JLabel("0");
    private final JLabel activeCount = new JLabel("0");
    private final JLabel requestCount = new JLabel("0");

    // One shared progress bar is used for transfer feedback in this interface.
    private final JProgressBar outgoingProgress = new JProgressBar();
    private final JLabel transferStatus = new JLabel("Ready to share files");
    // Read-only event history shown in the Overview activity card.
    private final JTextArea activityLog = new JTextArea(5, 30);

    // References to the networking services managed by this window.
    private DeviceDiscovery discovery;
    private GuiFileReceiver receiver;

    // Incoming files are initially saved in the user's Downloads directory.
    private Path saveFolder = Path.of(
            System.getProperty("user.home"), "Downloads"
    );

    // Current transfer-related state and service-start flags.
    // Tracks the number of transfers currently treated as active by the GUI.
    private int activeTransfers;
    // The local file selected by the user for the next outgoing transfer.
    private File chosenFile;

    // These flags describe whether each local service successfully started.
    private boolean receiverStarted;
    private boolean discoveryStarted;

    /*
     * Construct and initialise the main window. The order matters: build the
     * window containers, register the pages, show the initial page, start the
     * LAN services, and arrange for those services to stop when the window closes.
     */
    public MainFrame() {
        // Set the title displayed in the operating-system window frame.
        super("LANShare");

        // Closing the main window exits the application.
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        // Set a minimum usable window size and a larger initial size.
        setMinimumSize(new Dimension(920, 650));
        setSize(1120, 760);
        setLocationRelativeTo(null);

        // Configure the JFrame's content area and its top-level layout.
        getContentPane().setBackground(BACKGROUND);
        setLayout(new BorderLayout());

        // Assemble the two permanent regions: navigation at the left and the
        // page area in the centre.
        add(buildSidebar(), BorderLayout.WEST);
        add(buildMainArea(), BorderLayout.CENTER);

        // Construct and register all four CardLayout pages before displaying one.
        addPages();
        showPage("Overview");

        // Start file receiving and automatic local-network device discovery.
        startNetworkServices();

        // Clean up sockets/services when the user closes the application.
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                stopNetworkServices();
            }
        });
    }

    /*
     * Build the fixed left-hand navigation sidebar. Each navigation button
     * switches the CardLayout to the page with the matching name.
     */
    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(236, 0));
        sidebar.setBackground(AppTheme.SIDEBAR);
        sidebar.setBorder(new EmptyBorder(24, 16, 20, 16));

        JPanel upper = new JPanel();
        upper.setOpaque(false);
        upper.setLayout(new BoxLayout(upper, BoxLayout.Y_AXIS));

        JLabel brand = AppTheme.label("LANShare", 22, Font.BOLD, Color.WHITE);
        brand.setBorder(new EmptyBorder(4, 10, 2, 0));

        JLabel caption = AppTheme.label(
                "PRIVATE FILE SHARING", 10, Font.BOLD, new Color(161, 176, 199));
        caption.setBorder(new EmptyBorder(0, 11, 26, 0));

        upper.add(brand);
        upper.add(caption);

        for (String item : List.of("Overview", "Devices", "Transfers", "Settings")) {
            JButton nav = new JButton(item);
            nav.setHorizontalAlignment(SwingConstants.LEFT);
            nav.setFont(AppTheme.font(14, Font.BOLD));
            nav.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            nav.putClientProperty("FlatLaf.style",
                    "arc: 12; borderWidth: 0; focusWidth: 0; "
                            + "background: #111A2E; foreground: #DBE3EF; "
                            + "hoverBackground: #1E2A47; pressedBackground: #26345A; "
                            + "margin: 11,14,11,14");
            nav.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            nav.addActionListener(e -> showPage(item));

            upper.add(nav);
            upper.add(Box.createVerticalStrut(4));
        }

        JPanel bottom = new JPanel(new BorderLayout(10, 0));
        bottom.setOpaque(false);
        bottom.setBorder(new EmptyBorder(12, 10, 0, 0));

        String user = System.getProperty("user.name", "My device");

        bottom.add(new AppTheme.Avatar(
                AppTheme.initials(user), 36,
                AppTheme.avatarColor(user), Color.WHITE), BorderLayout.WEST);

        JPanel who = new JPanel();
        who.setOpaque(false);
        who.setLayout(new BoxLayout(who, BoxLayout.Y_AXIS));
        who.add(AppTheme.label("THIS COMPUTER", 10, Font.BOLD,
                new Color(161, 176, 199)));
        who.add(AppTheme.label(user, 13, Font.BOLD, Color.WHITE));

        bottom.add(who, BorderLayout.CENTER);

        sidebar.add(upper, BorderLayout.NORTH);
        sidebar.add(bottom, BorderLayout.SOUTH);

        return sidebar;
    }


    /*
     * Build the main content region to the right of the sidebar. It contains a
     * page-title/status header and pageHost, where CardLayout displays a page.
     */
    private JPanel buildMainArea() {
        JPanel main = new JPanel(new BorderLayout(0, 18));
        main.setBackground(BACKGROUND);
        main.setBorder(new EmptyBorder(22, 26, 24, 26));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        pageTitle.setFont(AppTheme.font(26, Font.BOLD));
        pageTitle.setForeground(AppTheme.TEXT);

        connectionBadge.setPill("Starting LAN services…", WARN_TEXT, WARN_BG);

        header.add(pageTitle, BorderLayout.WEST);
        header.add(connectionBadge, BorderLayout.EAST);

        pageHost.setOpaque(false);

        main.add(header, BorderLayout.NORTH);
        main.add(pageHost, BorderLayout.CENTER);

        return main;
    }


    /*
     * Build each page once and register it with CardLayout under a stable name.
     * showPage() uses these names to switch between the panels.
     */
    private void addPages() {
        pageHost.add(buildOverview(), "Overview");
        pageHost.add(buildDevices(), "Devices");
        pageHost.add(buildTransfers(), "Transfers");
        pageHost.add(buildSettings(), "Settings");
    }

    /*
     * Construct the Overview dashboard: heading, summary counters, file-sharing
     * controls, nearby-device summary, and recent-activity log.
     */
    private JPanel buildOverview() {
        JPanel page = verticalPage();

        page.add(heading(
                "Share files with devices nearby",
                "Choose a device and a file to start a transfer."
        ));

        // Three equally sized statistic cards arranged in one row.
        JPanel summary = new JPanel(new GridLayout(1, 3, 12, 0));
        summary.setOpaque(false);

        // Each card receives a title, a live JLabel value, and explanatory text.
        // Passing the JLabel lets later updates change the displayed counter.
        summary.add(statCard(
                "NEARBY DEVICES",
                deviceCount,
                "Discovered on your local network"
        ));

        summary.add(statCard(
                "ACTIVE TRANSFERS",
                activeCount,
                "Sending or receiving now"
        ));

        summary.add(statCard(
                "INCOMING REQUESTS",
                requestCount,
                "Waiting for your approval"
        ));

        page.add(summary);

        // Main file-sharing card: description at NORTH, file controls at CENTER,
        // and status/progress information at SOUTH.
        JPanel share = card(new BorderLayout(16, 12));

        // Stack the 'Send a file' title and its explanation vertically.
        JPanel shareText = new JPanel();
        shareText.setOpaque(false);
        shareText.setLayout(new BoxLayout(shareText, BoxLayout.Y_AXIS));

        shareText.add(label("Send a file", 17, NAVY, true));
        shareText.add(Box.createVerticalStrut(5));
        shareText.add(label(
                "Choose a nearby device and a file to send over your local network.",
                12, MUTED, false
        ));

        share.add(shareText, BorderLayout.NORTH);

        // The selected filename occupies the centre; the controls sit on the right.
        JPanel fileRow = new JPanel(new BorderLayout(12, 0));
        fileRow.setOpaque(false);

        selectedFile.setForeground(MUTED);
        selectedFile.setBorder(new EmptyBorder(10, 2, 10, 2));

        // Let the user choose a local file using a file chooser.
        JButton browse = secondaryButton("Browse files");
        // Run file selection only after the Browse button is clicked.
        browse.addActionListener(e -> chooseFile());

        fileRow.add(selectedFile, BorderLayout.CENTER);

        // Group the device dropdown and the two action buttons in a right-aligned row.
        JPanel sendControls = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 7, 0)
        );
        sendControls.setOpaque(false);

        // Give the peer dropdown a preferred size and a custom Device display renderer.
        peerPicker.setPreferredSize(new Dimension(155, 36));
        peerPicker.setRenderer(deviceRenderer());

        // The primary action initiates sending the selected file to the selected peer.
        JButton send = primaryButton("Send file");
        // Validate the user's selections and start the outgoing transfer.
        send.addActionListener(e -> sendSelectedFile());

        sendControls.add(peerPicker);
        sendControls.add(browse);
        sendControls.add(send);

        fileRow.add(sendControls, BorderLayout.EAST);
        share.add(fileRow, BorderLayout.CENTER);

        // Footer displays transfer status, progress, and the incoming-approval reminder.
        JPanel shareFooter = new JPanel(new BorderLayout(6, 4));
        shareFooter.setOpaque(false);

        shareFooter.add(transferStatus, BorderLayout.NORTH);

        // Show percentage/status text inside the progress bar; keep it hidden until needed.
        outgoingProgress.setStringPainted(true);
        outgoingProgress.setVisible(false);

        shareFooter.add(outgoingProgress, BorderLayout.CENTER);
        shareFooter.add(label(
                "The other device will be asked to approve the incoming file.",
                11, MUTED, false
        ), BorderLayout.SOUTH);

        share.add(shareFooter, BorderLayout.SOUTH);

        page.add(share);

        // Bottom dashboard row: nearby devices on one side and activity on the other.
        JPanel split = new JPanel(new GridLayout(1, 2, 12, 0));
        split.setOpaque(false);

        split.add(deviceSummaryCard());
        split.add(activityCard());

        page.add(split);
        page.add(Box.createVerticalGlue());

        return page;
    }

    /*
     * Build the full Devices page. It displays discovered peers and provides a
     * manual refresh action that sends another discovery broadcast.
     */
    private JPanel buildDevices() {
        JPanel page = verticalPage();

        page.add(heading(
                "Nearby devices",
                "LANShare automatically looks for devices on your local network."
        ));

        JPanel panel = card(new BorderLayout(12, 12));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);

        top.add(
                label("Devices on your local network", 16, NAVY, true),
                BorderLayout.WEST
        );

        // Ask the discovery service to broadcast immediately instead of waiting
        // for its regular discovery cycle.
        JButton refresh = secondaryButton("Refresh list");

        // Guard against a service that failed to start, and report broadcast errors.
        refresh.addActionListener(e -> {
            try {
                if (discoveryStarted && discovery != null) {
                    discovery.broadcast();
                    // Outgoing transfers are stored as text entries in outgoingModel.
                } else {
                    showError("Device discovery is not running.");
                }
            } catch (Exception ex) {
                showError(
                        "Could not send a discovery broadcast: " + ex.getMessage()
                );
            }
        });

        top.add(refresh, BorderLayout.EAST);
        panel.add(top, BorderLayout.NORTH);

        // Only one peer can be selected at a time. Use the same renderer as the
        // Overview dropdown so device names and IP addresses look consistent.
        deviceList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        deviceList.setCellRenderer(deviceRenderer());
        deviceList.setBackground(Color.WHITE);

        // Keep the main peer dropdown in sync when a user selects a device here.
        deviceList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()
                    && deviceList.getSelectedValue() != null) {
                peerPicker.setSelectedItem(deviceList.getSelectedValue());
            }
        });

        // JScrollPane supplies scrolling when the discovered-device list is long.
        panel.add(new JScrollPane(deviceList), BorderLayout.CENTER);

        page.add(panel);
        page.add(Box.createVerticalGlue());

        return page;
    }

    /*
     * Build the Transfers page with separate columns for outgoing transfers
     * and incoming requests awaiting the user's approval or rejection.
     */
    private JPanel buildTransfers() {
        JPanel page = verticalPage();

        page.add(heading(
                "Transfers",
                "View outgoing files and approve incoming requests."
        ));

        // Two equal-width columns keep sent items and incoming requests separate.
        JPanel columns = new JPanel(new GridLayout(1, 2, 14, 0));
        columns.setOpaque(false);

        // false selects the outgoing-transfer list; true selects incoming requests.
        columns.add(transferColumn("Outgoing", false));
        columns.add(transferColumn("Incoming requests", true));

        page.add(columns);

        page.add(label(
                "Incoming files are saved with a received_ prefix in your selected folder.",
                12, MUTED, false
        ));

        page.add(Box.createVerticalGlue());

        return page;
    }

    /*
     * Reusable builder for either Transfers column. The incoming flag determines
     * which list model, renderer, and action buttons are displayed.
     */
    private JPanel transferColumn(String title, boolean incoming) {
        JPanel panel = card(new BorderLayout(8, 10));

        panel.add(label(title, 16, NAVY, true), BorderLayout.NORTH);

        // JComponent is used because either branch supplies a different JList type.
        JComponent listComponent;

        // Incoming requests need a custom renderer to show filename, sender, and size.
        if (incoming) {
            // Render each incoming request as a styled row. Selection changes
            // the row background to make the selected request clear.
            incomingList.setCellRenderer((list, request, index, selected, focus) -> {
                JLabel item = new JLabel(
                        request.fileName + "  ·  " + request.sender
                                + "  ·  " + readableSize(request.size)
                );

                item.setOpaque(true);
                item.setBackground(
                        selected ? AppTheme.SELECTION : Color.WHITE
                );
                item.setBorder(new EmptyBorder(8, 8, 8, 8));

                return item;
            });

            listComponent = incomingList;

        } else {
            JList<String> outgoing = new JList<>(outgoingModel);
            outgoing.setBackground(Color.WHITE);
            listComponent = outgoing;
        }

        // Make the selected list scrollable and give its viewport a subtle border.
        JScrollPane scroll = new JScrollPane(listComponent);
        scroll.setBorder(
                BorderFactory.createLineBorder(new Color(231, 235, 241))
        );

        panel.add(scroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 7, 0)
        );
        actions.setOpaque(false);

        // Incoming requests can be approved or rejected. Outgoing cancellation is
        // currently unavailable because FileClient exposes no cancellation API.
        if (incoming) {
            JButton approve = secondaryButton("Approve");
            JButton reject = secondaryButton("Reject");

            // Complete the selected request's decision with approval or rejection.
            approve.addActionListener(e -> decideIncoming(true));
            reject.addActionListener(e -> decideIncoming(false));

            // Keep the decision buttons disabled until an incoming request is selected.
            incomingList.addListSelectionListener(e -> {
                boolean selected = !e.getValueIsAdjusting()
                        && incomingList.getSelectedValue() != null;

                approve.setEnabled(selected);
                reject.setEnabled(selected);
            });

            approve.setEnabled(false);
            reject.setEnabled(false);

            actions.add(approve);
            actions.add(reject);

        } else {
            JButton cancel = secondaryButton("Cancel transfer");
            cancel.setEnabled(false);
            cancel.setToolTipText(
                    "The existing FileClient does not expose transfer cancellation."
            );

            actions.add(cancel);
        }

        panel.add(actions, BorderLayout.SOUTH);

        return panel;
    }

    /*
     * Build the Settings page. It displays the local device label, lets the user
     * choose the incoming-file destination, and explains the approval behaviour.
     */
    private JPanel buildSettings() {
        JPanel page = verticalPage();

        page.add(heading(
                "Settings",
                "Review the preferences that will be used by LANShare."
        ));

        // GridBagLayout is used because the settings form has label/control columns
        // and rows that need different horizontal sizing.
        JPanel settings = card(new GridBagLayout());

        // GridBagConstraints describes where each component goes and how it resizes.
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(11, 8, 11, 8);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 0;

        c.gridx = 0;
        c.gridy = 0;

        settings.add(label("Device name", 13, NAVY, true), c);

        // Display the local device label as read-only information.
        JTextField name = new JTextField(
                System.getProperty("user.name", "My device"), 23
        );
        // The current implementation does not allow changing the advertised device name here.
        name.setEditable(false);
        name.setToolTipText(
                "DeviceDiscovery currently uses this computer's network host name."
        );

        c.gridx = 1;
        c.weightx = 1;

        settings.add(name, c);

        c.gridx = 0;
        c.gridy = 1;
        c.weightx = 0;

        settings.add(label("Save incoming files to", 13, NAVY, true), c);

        // Folder path and Choose folder button share one row.
        JPanel folder = new JPanel(new BorderLayout(8, 0));
        folder.setOpaque(false);

        folder.add(folderValue, BorderLayout.CENTER);

        // Let the user select the directory used by the receiver for future incoming files.
        JButton chooseFolder = secondaryButton("Choose folder");
        chooseFolder.addActionListener(e -> chooseFolder());

        folder.add(chooseFolder, BorderLayout.EAST);

        c.gridx = 1;
        c.weightx = 1;

        settings.add(folder, c);

        c.gridx = 0;
        c.gridy = 2;
        c.weightx = 0;

        settings.add(label("Incoming files", 13, NAVY, true), c);

        // Approval is mandatory in this version; the checkbox communicates the policy
        // but is disabled because the behaviour is not configurable.
        JCheckBox approval = new JCheckBox(
                "Ask me before accepting a file"
        );
        approval.setSelected(true);
        approval.setOpaque(false);
        approval.setEnabled(false);

        c.gridx = 1;

        settings.add(approval, c);

        c.gridx = 1;
        c.gridy = 3;

        JLabel notConnected = label(
                "Device name is currently supplied by your computer. "
                        + "The selected folder is used for incoming files.",
                11, MUTED, false
        );

        settings.add(notConnected, c);

        page.add(settings);

        // Explain LANShare's local-network discovery and manual incoming approval.
        JPanel privacy = card(new BorderLayout(8, 6));

        privacy.add(
                label("Connection status", 14, NAVY, true),
                BorderLayout.NORTH
        );

        privacy.add(label(
                "LANShare receives files only after you approve each request. "
                        + "Discovery is limited to the local network.",
                12, MUTED, false
        ), BorderLayout.CENTER);

        page.add(privacy);
        page.add(Box.createVerticalGlue());

        return page;
    }

    /*
     * Display the page registered under 'name' and synchronise the header title.
     * The supplied String must match one of the names used in addPages().
     */
    private void showPage(String name) {
        pages.show(pageHost, name);
        pageTitle.setText(name);
    }

    // The following methods manage the lifetime of the UDP discovery and TCP receiver services.
    // ---------------------------------------------------------
    // NETWORK SERVICES
    // ---------------------------------------------------------

    /*
     * Start the GUI file receiver and the device-discovery service. Listener
     * callbacks bridge networking events back to Swing components. GUI updates
     * are scheduled with invokeLater so they run on Swing's Event Dispatch Thread.
     */
    private void startNetworkServices() {

        try {
            // Start the receiver on TCP port 5001. It asks this listener whether
            // each incoming file may be accepted and reports progress/results.
            receiver = new GuiFileReceiver(
                    5001,
                    saveFolder,
                    new GuiFileReceiver.Listener() {

                        @Override
                        // Called by the receiver when a sender requests a file transfer.
                        // The receiver worker waits here until the user decides.
                        public boolean approve(
                                String sender,
                                String fileName,
                                long size
                        ) throws ExecutionException {

                            // Create a request object so the GUI can display and resolve it.
                            IncomingRequest request =
                                    new IncomingRequest(sender, fileName, size);

                            // Swing components must be updated on the Event Dispatch Thread.
                            // Queue the incoming request for display without blocking the GUI.
                            SwingUtilities.invokeLater(() -> {
                                incomingModel.addElement(request);
                                requestCount.setText(
                                        Integer.toString(incomingModel.size())
                                );
                                setConnectedBadge();
                            });

                            try {
                                // Wait up to 60 seconds for the user's decision. This wait occurs
                                // on the receiver worker thread, not the Swing event thread.
                                boolean approved = request.decision.get(60, TimeUnit.SECONDS);

                                if (approved) {
                                    SwingUtilities.invokeLater(() -> {
                                        activeTransfers++;
                                        activeCount.setText(
                                                Integer.toString(activeTransfers)
                                        );

                                        transferStatus.setText(
                                                "Receiving " + fileName
                                        );
                                    });
                                }

                                return approved;

                                // If the user does not decide in time, reject the request.
                            } catch (TimeoutException e) {
                                SwingUtilities.invokeLater(() ->
                                        addActivity(
                                                "Incoming request expired: " + fileName
                                        )
                                );

                                return false;

                                // Preserve the thread's interrupted status before rejecting.
                            } catch (InterruptedException e) {
                                Thread.currentThread().interrupt();
                                return false;

                                // Remove the request from the pending list regardless of the outcome.
                            } finally {
                                SwingUtilities.invokeLater(() -> {
                                    incomingModel.removeElement(request);

                                    requestCount.setText(
                                            Integer.toString(incomingModel.size())
                                    );

                                    setConnectedBadge();
                                });
                            }
                        }

                        @Override
                        // Receiver callback reporting the number of bytes received so far.
                        public void progress(
                                String fileName,
                                long received,
                                long total
                        ) {
                            SwingUtilities.invokeLater(() ->
                                    showTransferProgress(
                                            "Receiving " + fileName,
                                            received,
                                            total
                                    )
                            );
                        }

                        @Override
                        // Receiver callback after a file has been saved successfully.
                        public void completed(
                                String fileName,
                                Path savedTo
                        ) {
                            SwingUtilities.invokeLater(() ->
                                    finishTransfer(
                                            "Received " + fileName
                                                    + " · saved to " + savedTo
                                    )
                            );
                        }

                        @Override
                        // Receiver callback for a failed receive; update counters and activity.
                        public void failed(
                                String fileName,
                                String detail,
                                boolean approved
                        ) {
                            SwingUtilities.invokeLater(() -> {
                                if (approved && activeTransfers > 0) {
                                    activeTransfers--;
                                }

                                activeCount.setText(
                                        Integer.toString(activeTransfers)
                                );

                                String message = "Receive failed: " + detail;

                                if (activeTransfers > 0) {
                                    message += " (" + activeTransfers
                                            + " other transfer(s) still active)";
                                }

                                transferStatus.setText(message);
                                addActivity(message);

                                updateProgressVisibility();
                            });
                        }
                    }
            );

            // Bind/start the TCP receiver and record whether startup succeeded.
            receiver.start();
            receiverStarted = true;

            addActivity("File receiver started on port 5001.");

        } catch (Exception e) {
            receiverStarted = false;

            showError(
                    "Could not start the file receiver on port 5001: "
                            + e.getMessage()
            );
        }

        try {
            // Create the UDP-based local-network discovery service.
            discovery = new DeviceDiscovery();

            // React when peers appear or disappear by refreshing the displayed device lists.
            discovery.setDeviceListener(new DeviceListener() {

                @Override
                public void onDeviceDiscovered(Device device) {
                    SwingUtilities.invokeLater(MainFrame.this::refreshDeviceList);
                }

                @Override
                public void onDeviceRemoved(String deviceId) {
                    SwingUtilities.invokeLater(MainFrame.this::refreshDeviceList);
                }
            });

            // Begin periodic discovery announcements and listening for peer announcements.
            discovery.start();
            discoveryStarted = true;

            addActivity("Device discovery started.");

        } catch (IOException e) {
            discoveryStarted = false;

            showError(
                    "Could not start device discovery: " + e.getMessage()
            );
        }

        setConnectedBadge();
    }

    /*
     * Release resources during application shutdown. Pending approvals are
     * rejected so receiver threads are not left waiting for user input.
     */
    private void stopNetworkServices() {

        // Reject pending requests before shutting down the receiver.
        for (int i = 0; i < incomingModel.size(); i++) {
            incomingModel.get(i).decision.complete(false);
        }

        if (discovery != null) {
            discovery.stop();
        }

        // If the receiver already exists, update its destination at runtime.
        if (receiver != null) {
            receiver.close();
        }

        receiverStarted = false;
        discoveryStarted = false;
    }

    // ---------------------------------------------------------
    // DEVICE DISCOVERY
    // ---------------------------------------------------------

    /*
     * Take a current snapshot of discovered peers, refresh both Swing list views
     * and the dropdown, preserve the current selection when possible, and update
     * the device counter and service badge.
     */
    private void refreshDeviceList() {
        if (discovery == null || !discoveryStarted) {
            return;
        }

        // Remember the selected device by its stable ID before rebuilding the dropdown.
        String selectedId = peerPicker.getSelectedItem() instanceof Device selected
                ? selected.getDeviceId()
                : null;

        // Obtain discovered devices, sort them by name for a predictable display order,
        // and collect them into a List for rebuilding the Swing models.
        List<Device> devices = discovery.getDiscoveredDevices()
                .values()
                .stream()
                .sorted((left, right) ->
                        left.getDeviceName().compareToIgnoreCase(
                                right.getDeviceName()
                        )
                )
                .toList();

        // Both JLists share deviceModel, so clearing/refilling it updates both views.
        // The dropdown has its own model and must be rebuilt separately.
        deviceModel.clear();
        peerPicker.removeAllItems();

        // Populate the two UI models and restore the selected peer if it still exists.
        for (Device device : devices) {
            deviceModel.addElement(device);
            peerPicker.addItem(device);

            if (device.getDeviceId().equals(selectedId)) {
                peerPicker.setSelectedItem(device);
            }
        }

        deviceCount.setText(Integer.toString(devices.size()));

        if (devices.isEmpty()) {
            peerPicker.setSelectedIndex(-1);
        }

        deviceList.repaint();
        overviewDeviceList.repaint();

        setConnectedBadge();
    }

    // ---------------------------------------------------------
    // SENDING FILES
    // ---------------------------------------------------------

    /*
     * Validate the selected file and target device, update the UI, then send on a
     * SwingWorker background thread so network I/O does not freeze the interface.
     */
    private void sendSelectedFile() {

        // Sending depends on a running discovery service because it resolves the target peer.
        if (!discoveryStarted || discovery == null) {
            showError("Device discovery is not running. Cannot send files.");
            return;
        }

        // Retrieve the selected Device object from the generic JComboBox.
        Device target = (Device) peerPicker.getSelectedItem();

        // Validate each prerequisite and return early with a helpful message if missing.
        if (chosenFile == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Choose a file first.",
                    "No file selected",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        if (!chosenFile.isFile()) {
            JOptionPane.showMessageDialog(
                    this,
                    "The selected file is no longer available.",
                    "File unavailable",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        if (target == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "No nearby device is available yet.",
                    "No device selected",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        // Capture the selected file and target for use by the background worker.
        File file = chosenFile;

        String activity = "Sending " + file.getName()
                + " to " + target.getDeviceName();

        outgoingModel.addElement(activity + " · starting");

        int outgoingIndex = outgoingModel.size() - 1;

        activeTransfers++;
        activeCount.setText(Integer.toString(activeTransfers));

        transferStatus.setText(
                activity + " · waiting for receiver approval"
        );

        outgoingProgress.setVisible(true);
        outgoingProgress.setIndeterminate(true);

        // SwingWorker runs doInBackground() off the Event Dispatch Thread and
        // runs done() on the Event Dispatch Thread when the operation finishes.
        new SwingWorker<Boolean, Void>() {

            @Override
            // Perform the potentially slow network send away from the GUI thread.
            protected Boolean doInBackground() {
                return discovery.sendFileToDevice(
                        target.getDeviceId(),
                        file
                );
            }

            @Override
            // Read the result and update Swing components after the background send ends.
            protected void done() {
                try {
                    boolean success = get();

                    String result = (success ? "Sent: " : "Failed: ")
                            + file.getName()
                            + " → "
                            + target.getDeviceName();

                    outgoingModel.set(outgoingIndex, result);

                    finishTransfer(
                            (success ? "Sent " : "Could not send ")
                                    + file.getName()
                                    + " to "
                                    + target.getDeviceName()
                    );

                } catch (Exception e) {
                    outgoingModel.set(
                            outgoingIndex,
                            "Failed: " + file.getName()
                    );

                    finishTransfer(
                            "Send failed: " + e.getMessage()
                    );
                }
            }
        }.execute();
    }

    // ---------------------------------------------------------
    // INCOMING REQUESTS
    // ---------------------------------------------------------

    /*
     * Resolve the currently selected incoming request. Completing its future
     * releases the receiver worker that is waiting for the user's decision.
     */
    private void decideIncoming(boolean approved) {

        IncomingRequest request = incomingList.getSelectedValue();

        if (request == null) {
            return;
        }

        // true accepts the file; false rejects it. CompletableFuture.complete()
        // also ensures the waiting receiver thread receives the decision.
        request.decision.complete(approved);

        addActivity(
                (approved ? "Approved " : "Rejected ")
                        + request.fileName
                        + " from "
                        + request.sender
        );

        incomingList.clearSelection();
    }

    // ---------------------------------------------------------
    // TRANSFER STATUS
    // ---------------------------------------------------------

    /*
     * Update the shared transfer status and progress bar. The receiver and sender
     * callbacks use this display to report byte progress and a percentage.
     */
    private void showTransferProgress(
            String label,
            long current,
            long total
    ) {
        transferStatus.setText(
                label + " · "
                        + readableSize(current)
                        + " / "
                        + readableSize(total)
        );

        outgoingProgress.setIndeterminate(false);
        outgoingProgress.setVisible(true);
        outgoingProgress.setValue(
                total == 0
                        ? 100
                        : (int) Math.min(100, current * 100 / total)
        );

        outgoingProgress.setStringPainted(true);

        outgoingProgress.setString(
                total == 0
                        ? "Complete"
                        : (current * 100 / total) + "%"
        );
    }

    /*
     * Mark a transfer as finished, update the active counter and status text,
     * append an activity entry, and hide/reset progress when no transfers remain.
     */
    private void finishTransfer(String message) {

        if (activeTransfers > 0) {
            activeTransfers--;
        }

        activeCount.setText(Integer.toString(activeTransfers));
        transferStatus.setText(message);

        addActivity(message);

        updateProgressVisibility();
    }


    // Reset and hide the progress bar when idle; otherwise show that another
    // transfer is still active. This is a shared progress display, not per-transfer UI.
    private void updateProgressVisibility() {

        if (activeTransfers == 0) {
            outgoingProgress.setIndeterminate(false);
            outgoingProgress.setValue(0);
            outgoingProgress.setString("");
            outgoingProgress.setVisible(false);

        } else {
            outgoingProgress.setVisible(true);
            outgoingProgress.setIndeterminate(true);
            outgoingProgress.setString("Other transfer(s) still active");
        }
    }


    // ---------------------------------------------------------
    // CONNECTION STATUS
    // ---------------------------------------------------------

    /*
     * Choose the header badge text and colour from the current service-start
     * flags and pending incoming-request count. This reports local service
     * availability, not whether the computer has Internet access.
     */
    private void setConnectedBadge() {

        if (!incomingModel.isEmpty()) {
            connectionBadge.setPill(
                    incomingModel.size() + " request(s) awaiting approval",
                    WARN_TEXT, WARN_BG);
            return;
        }

        if (receiverStarted && discoveryStarted) {
            connectionBadge.setPill(
                    "LAN services running", AppTheme.SUCCESS, AppTheme.SUCCESS_BG);

        } else if (!receiverStarted && !discoveryStarted) {
            connectionBadge.setPill(
                    "LAN services unavailable", AppTheme.DANGER, AppTheme.DANGER_BG);

        } else if (!receiverStarted) {
            connectionBadge.setPill("File receiving unavailable", WARN_TEXT, WARN_BG);

        } else {
            connectionBadge.setPill("Device discovery unavailable", WARN_TEXT, WARN_BG);
        }
    }

    private void showError(String message) {
        connectionBadge.setPill(
                "Service issue", AppTheme.DANGER, AppTheme.DANGER_BG);
        addActivity(message);
    }

    // ---------------------------------------------------------
    // FILE AND FOLDER SELECTION
    // ---------------------------------------------------------

    /*
     * Open a file chooser rooted at the user's home directory. If a file is
     * selected, remember it and show its name and size in the Overview page.
     */
    private void chooseFile() {

        // JFileChooser provides the standard operating-system file-selection dialog.
        JFileChooser chooser = new JFileChooser(
                FileSystemView.getFileSystemView().getHomeDirectory()
        );

        // Only update the selected file when the user confirms the dialog.
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            chosenFile = chooser.getSelectedFile();

            selectedFile.setText(
                    chosenFile.getName()
                            + "  ·  "
                            + readableSize(chosenFile.length())
            );

            selectedFile.setForeground(NAVY);
        }
    }

    /*
     * Let the user choose a destination directory. Update the receiver's
     * destination immediately so subsequent incoming files use the new folder.
     */
    private void chooseFolder() {

        JFileChooser chooser = new JFileChooser(folderValue.getText());
        // Restrict selection to directories rather than individual files.
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);

        // Apply the new destination only after the user confirms a folder.
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {

            saveFolder = chooser.getSelectedFile().toPath();
            folderValue.setText(saveFolder.toString());

            if (receiver != null) {
                receiver.setDestination(saveFolder);
            }

            addActivity(
                    "Incoming files will be saved to " + saveFolder
            );
        }
    }

    // ---------------------------------------------------------
    // ACTIVITY LOG
    // ---------------------------------------------------------

    /*
     * Append a timestamped event to the activity log. The thread check ensures
     * that JTextArea is modified on Swing's Event Dispatch Thread even when a
     * networking callback invokes this method from a worker thread.
     */
    private void addActivity(String message) {

        // If called from a background thread, queue this same operation on the EDT
        // and return immediately; the queued call will then pass this check.
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> addActivity(message));
            return;
        }

        // Add a local time (without nanoseconds) so users can follow event order.
        String timestamp = java.time.LocalTime.now()
                .withNano(0)
                .toString();

        activityLog.append(timestamp + "  " + message + "\n");

        // Scroll the text area to the end so the newest activity is visible.
        activityLog.setCaretPosition(
                activityLog.getDocument().getLength()
        );
    }

    // ---------------------------------------------------------
    // GUI COMPONENT HELPERS
    // ---------------------------------------------------------

    /*
     * GUI component helpers below centralise repeated construction and styling.
     * verticalPage() creates a transparent panel whose children stack vertically.
     */
    private JPanel verticalPage() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        return panel;
    }

    // Reusable two-line page heading: bold title followed by a muted subtitle.
    private JPanel heading(String title, String subtitle) {

        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        panel.add(label(title, 19, NAVY, true));
        panel.add(Box.createVerticalStrut(4));
        panel.add(label(subtitle, 12, MUTED, false));

        panel.setBorder(new EmptyBorder(0, 0, 4, 0));

        return panel;
    }

    // Overload accepting a String value: convert it to a styled JLabel and
    // delegate to the JLabel overload. The overloads avoid duplicating card layout.
    private JPanel statCard(
            String title,
            String value,
            String detail
    ) {
        return statCard(
                title,
                label(value, 25, NAVY, true),
                detail
        );
    }

    // Build a statistics card using the supplied JLabel. Passing a live JLabel
    // allows counters to be updated later without rebuilding the card.
    private JPanel statCard(
            String title,
            JLabel value,
            String detail
    ) {

        JPanel card = card(new BorderLayout(4, 8));

        card.add(label(title, 10, MUTED, true), BorderLayout.NORTH);

        value.setFont(value.getFont().deriveFont(Font.BOLD, 25f));
        value.setForeground(NAVY);

        card.add(value, BorderLayout.CENTER);
        card.add(label(detail, 10, MUTED, false), BorderLayout.SOUTH);

        card.setPreferredSize(new Dimension(0, 104));

        return card;
    }

    /*
     * Build the compact Overview list of nearby devices. It shares deviceModel
     * with the full Devices page, and selecting an item synchronises peerPicker.
     */
    private JPanel deviceSummaryCard() {

        JPanel panel = card(new BorderLayout(8, 8));

        panel.add(
                label("Nearby devices", 15, NAVY, true),
                BorderLayout.NORTH
        );

        overviewDeviceList.setCellRenderer(deviceRenderer());
        overviewDeviceList.setBackground(Color.WHITE);
        overviewDeviceList.setVisibleRowCount(3);

        overviewDeviceList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()
                    && overviewDeviceList.getSelectedValue() != null) {
                peerPicker.setSelectedItem(
                        overviewDeviceList.getSelectedValue()
                );
            }
        });

        panel.add(
                new JScrollPane(overviewDeviceList),
                BorderLayout.CENTER
        );

        return panel;
    }

    // Build the Recent activity card and configure its text area as read-only,
    // word-wrapped output with automatic scrolling performed by addActivity().
    private JPanel activityCard() {

        JPanel panel = card(new BorderLayout(8, 8));

        panel.add(
                label("Recent activity", 15, NAVY, true),
                BorderLayout.NORTH
        );

        activityLog.setEditable(false);
        activityLog.setLineWrap(true);
        activityLog.setWrapStyleWord(true);
        activityLog.setBorder(new EmptyBorder(8, 8, 8, 8));

        panel.add(new JScrollPane(activityLog), BorderLayout.CENTER);

        return panel;
    }

    /*
     * Supply one renderer for Device objects in both the JComboBox and JLists.
     * It controls presentation only: each list item remains the original Device.
     */
    private ListCellRenderer<? super Device> deviceRenderer() {

        return (list, device, index, selected, focus) -> {

            if (device == null) {
                return new JLabel("Choose a nearby device…");
            }

            JPanel row = new JPanel(new BorderLayout(10, 0));
            row.setOpaque(true);
            row.setBackground(selected ? AppTheme.SELECTION : Color.WHITE);
            row.setBorder(new EmptyBorder(7, 9, 7, 9));

            row.add(new AppTheme.Avatar(
                            AppTheme.initials(device.getDeviceName()), 30,
                            AppTheme.avatarColor(device.getDeviceId()), Color.WHITE),
                    BorderLayout.WEST);

            row.add(AppTheme.label(
                            device.getDeviceName(), 13, Font.BOLD, AppTheme.TEXT),
                    BorderLayout.CENTER);

            row.add(AppTheme.label(
                            device.getIpAddress(), 11, Font.PLAIN, AppTheme.MUTED),
                    BorderLayout.EAST);

            return row;
        };
    }

    // Shared card factory: accept a layout manager and apply the common white
    // background, subtle outline, padding, and left alignment.
    private JPanel card(LayoutManager layout) {

        AppTheme.RoundedPanel panel = new AppTheme.RoundedPanel(
                layout, 16, AppTheme.SURFACE, AppTheme.BORDER);

        panel.setBorder(new EmptyBorder(14, 14, 14, 14));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);

        return panel;
    }

    private JLabel label(String text, int size, Color color, boolean bold) {
        return AppTheme.label(text, size, bold ? Font.BOLD : Font.PLAIN, color);
    }

    private JButton primaryButton(String text) {
        return AppTheme.primaryButton(text);
    }

    private JButton secondaryButton(String text) {
        return AppTheme.secondaryButton(text);
    }

    /*
     * Convert a byte count into a human-readable display string. The method
     * uses 1024-based units and currently displays bytes, kilobytes, or megabytes.
     */
    private String readableSize(long bytes) {

        // Keep very small files in bytes; otherwise convert to larger units.
        if (bytes < 1024) {
            return bytes + " B";
        }

        // 1024 bytes make one KB. The L suffix makes the threshold a long value.
        if (bytes < 1024L * 1024) {
            // Values at or above one MB are displayed in megabytes with one decimal place.
            return String.format("%.1f KB", bytes / 1024.0);
        }

        return String.format(
                "%.1f MB",
                bytes / (1024.0 * 1024.0)
        );
    }
}

