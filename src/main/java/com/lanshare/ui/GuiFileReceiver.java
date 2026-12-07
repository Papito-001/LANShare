
package com.lanshare.ui;

// Import Java I/O classes for reading incoming data and writing received files.
import java.io.*;

// Import networking classes for TCP connections and server communication.
import java.net.*;

// Import NIO classes for file and directory operations.
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

// Import concurrency utilities for managing background transfer threads.
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// This class handles incoming file transfers for LANShare.
// AutoCloseable allows the receiver to provide a cleanup method through close().
public final class GuiFileReceiver implements AutoCloseable {

    // Maximum file size allowed by LANShare: 1 GB (1,073,741,824 bytes).
    // static means it belongs to the class, while final prevents reassignment.
    private static final long MAX_FILE_SIZE = 1024L * 1024 * 1024; // 1 GB

    // Interface used to communicate file-transfer events to the GUI.
    // MainFrame provides an implementation of these methods.
    interface Listener {

        // Requests the user's approval before accepting an incoming file.
        // Returns true if accepted and false if rejected.
        boolean approve(String sender, String fileName, long size) throws Exception;

        // Reports how many bytes have been received during a transfer.
        void progress(String fileName, long received, long total);

        // Notifies the GUI when a file has been successfully received.
        void completed(String fileName, Path savedTo);

        // Notifies the GUI when a transfer fails.
        // The approved parameter indicates whether the file was already approved.
        void failed(String fileName, String detail, boolean approved);
    }

    // TCP port on which this receiver listens for incoming connections.
    private final int port;

    // Folder where incoming files will be saved.
    // volatile ensures other threads see changes to this reference.
    private volatile Path destination;

    // Stores the listener implementation provided by the GUI.
    private final Listener listener;

    // Thread pool responsible for handling incoming file-transfer tasks.
    // A cached thread pool can create new threads when needed and reuse idle ones.
    private final ExecutorService workers = Executors.newCachedThreadPool();

    // Indicates whether the receiver is currently running.
    // volatile makes updates visible across threads.
    private volatile boolean running;

    // ServerSocket listens for incoming TCP connections.
    // volatile makes changes to this reference visible across threads.
    private volatile ServerSocket server;


    // CONSTRUCTOR
    // Receives the TCP port, destination folder and GUI listener.
    GuiFileReceiver(int port, Path destination, Listener listener) {

        // Store the supplied port number.
        this.port = port;

        // Store the folder where incoming files should be saved.
        this.destination = destination;

        // Store the GUI listener used for transfer notifications.
        this.listener = listener;

        // Ensure that the required destination and listener are provided.
        // Throw an exception if either one is missing.
        if (destination == null || listener == null) {
            throw new IllegalArgumentException("Destination and listener are required.");
        }
    }


    // DESTINATION UPDATE METHOD
    // Allows the application to change the folder used for incoming files.
    void setDestination(Path destination) {

        // Prevent the destination from being changed to null.
        if (destination == null) {
            throw new IllegalArgumentException("Destination cannot be null.");
        }

        // Update the receiver's destination folder.
        this.destination = destination;
    }


    // START METHOD
    // Starts the file receiver and its background connection-accepting thread.
    // synchronized prevents multiple threads from starting the same receiver simultaneously.
    // IOException may occur during directory creation or server socket initialization.
    synchronized void start() throws IOException {

        // If the receiver is already running, exit without starting another server.
        if (running) {
            return;
        }

        // Create the destination directory if it does not already exist.
        // Missing parent directories are also created.
        Files.createDirectories(destination);

        // Create the ServerSocket and bind it to the specified TCP port.
        server = new ServerSocket(port);

        // Mark the receiver as running.
        running = true;

        // Create a separate thread responsible for accepting incoming connections.
        Thread acceptor = new Thread(() -> {

            // Keep accepting connections while the receiver is running.
            while (running) {
                try {

                    // Wait for another computer to connect.
                    // accept() returns a Socket representing that connection.
                    Socket socket = server.accept();

                    // Submit the connection to the worker pool.
                    // A worker will execute receive(socket) independently.
                    // This allows the acceptor to continue accepting other connections.
                    workers.execute(() -> receive(socket));

                } catch (IOException e) {

                    // Handle networking errors that occur while accepting connections.
                    // Only report the error if the receiver is still supposed to be running.
                    if (running) {
                        listener.failed("", e.getMessage(), false);
                    }

                } catch (RuntimeException e) {

                    // Handle unchecked errors that may occur during connection handling
                    // or when submitting a task to the executor service.
                    if (running) {
                        listener.failed("", e.getMessage(), false);
                    }
                }
            }

        }, "lanshare-gui-receiver"); // Assign a recognizable name to the acceptor thread.

        // Mark the acceptor as a daemon thread.
        // It will not prevent the JVM from exiting when all non-daemon threads finish.
        acceptor.setDaemon(true);

        // Start the acceptor thread.
        // start() executes its task on a separate thread.
        acceptor.start();
    }


    // RECEIVE METHOD
    // Handles one incoming file-transfer connection.
    // Each accepted Socket is passed to a separate worker task.
    private void receive(Socket socket) {

        // Default filename used when the actual filename has not yet been received.
        String fileName = "incoming file";

        // Stores the path of the file being received.
        // Initially null because the destination file has not been created yet.
        Path partialFile = null;

        // Tracks whether the user has approved the incoming file.
        boolean approved = false;

        // Tracks whether the destination file has actually been created.
        // Used later to determine whether cleanup is necessary.
        boolean fileCreated = false;

        // Try-with-resources automatically closes the socket and its streams
        // when the transfer finishes or an exception occurs.
        try (
                socket;
                DataInputStream input = new DataInputStream(socket.getInputStream());
                DataOutputStream output = new DataOutputStream(socket.getOutputStream())
        ) {

            // Set a 60-second timeout for socket read operations.
            // Prevents a read from waiting indefinitely when data stops arriving.
            socket.setSoTimeout(60_000);

            // Read the filename sent by FileClient using writeUTF().
            String suppliedName = input.readUTF();

            // Read the file size sent by FileClient using writeLong().
            long fileSize = input.readLong();


            // FILENAME VALIDATION
            // Reject filenames that are empty or contain path separators or null characters.
            // This helps prevent unsafe paths from being supplied by another computer.
            if (suppliedName == null || suppliedName.isBlank()
                    || suppliedName.contains("/")
                    || suppliedName.contains("\\")
                    || suppliedName.indexOf('\0') >= 0) {

                // Tell the sender that the incoming file has been rejected.
                output.writeBoolean(false);

                // Force the rejection response to be sent immediately.
                output.flush();

                // Stop processing this connection.
                return;
            }


            // Convert the supplied filename into a Path object.
            // This allows Java to validate and extract the filename component.
            try {
                Path suppliedPath = Path.of(suppliedName);

                // Reject the path if it does not contain a valid filename component.
                if (suppliedPath.getFileName() == null) {
                    output.writeBoolean(false);
                    output.flush();
                    return;
                }

                // Extract only the filename rather than using the supplied path.
                fileName = suppliedPath.getFileName().toString();

            } catch (InvalidPathException e) {

                // Reject the supplied filename if Java considers its path invalid.
                output.writeBoolean(false);
                output.flush();
                return;
            }


            // Validate the extracted filename and the supplied file size.
            // Files larger than MAX_FILE_SIZE or with invalid names are rejected.
            if (fileName.isBlank()
                    || fileName.equals(".")
                    || fileName.equals("..")
                    || fileSize < 0
                    || fileSize > MAX_FILE_SIZE) {

                // Inform the sender that the file cannot be accepted.
                output.writeBoolean(false);
                output.flush();
                return;
            }


            // DESTINATION PREPARATION

            // Convert the destination folder to an absolute path and normalize it.
            // Normalization removes unnecessary path elements such as "." and "..".
            Path folder = destination.toAbsolutePath().normalize();

            // Ensure the destination directory exists.
            Files.createDirectories(folder);

            // Construct the destination filename.
            // The received_ prefix helps distinguish incoming files.
            // normalize() resolves unnecessary path elements in the resulting path.
            partialFile = folder.resolve("received_" + fileName).normalize();

            // Ensure the resulting file is directly inside the intended destination folder.
            // Also reject the transfer if a file with that name already exists.
            if (!partialFile.getParent().equals(folder)) {
                output.writeBoolean(false);
                output.flush();
                return;
            }

            partialFile = uniquePath(folder, fileName);


            // USER APPROVAL
            // Ask the GUI whether the incoming file should be accepted.
            // The sender's IP address, filename and file size are supplied.
            if (!listener.approve(
                    socket.getInetAddress().getHostAddress(),
                    fileName,
                    fileSize)) {

                // If the user rejects the file, notify the sender.
                output.writeBoolean(false);
                output.flush();
                return;
            }

            // Record that the user has approved the incoming file.
            approved = true;


            // FILE CREATION
            // Create the destination file before telling the sender to begin transmission.
            // CREATE_NEW prevents accidentally overwriting an existing file.
            // WRITE opens the file for writing.
            OutputStream fileStream = Files.newOutputStream(
                    partialFile,
                    StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.WRITE
            );

            // Record that the destination file has been created.
            // This allows the catch block to clean it up if the transfer fails.
            fileCreated = true;

            // Inform FileClient that the receiver has accepted the transfer.
            // The sender can now begin transmitting the file contents.
            output.writeBoolean(true);
            output.flush();


            // FILE RECEIVING
            // Use try-with-resources to ensure the destination file stream is closed.
            try (OutputStream file = fileStream) {

                // Create an 8 KB buffer for temporarily holding incoming file bytes.
                // This avoids loading the entire file into memory.
                byte[] buffer = new byte[8192];

                // Tracks the total number of bytes received so far.
                long received = 0;

                // Continue receiving data until the expected file size is reached.
                while (received < fileSize) {

                    // Read bytes from the network input stream into the buffer.
                    // The third argument limits the read to the number of bytes still expected.
                    int count = input.read(
                            buffer,
                            0,
                            (int) Math.min(buffer.length, fileSize - received)
                    );

                    // If read() returns -1, the sender disconnected before
                    // the expected number of bytes was received.
                    if (count == -1) {
                        throw new EOFException(
                                "Connection ended before the file was complete."
                        );
                    }

                    // Write the bytes actually received into the destination file.
                    file.write(buffer, 0, count);

                    // Update the total number of bytes successfully received.
                    received += count;

                    // Notify the GUI so it can update the transfer progress.
                    listener.progress(fileName, received, fileSize);
                }
            }


            // TRANSFER COMPLETION
            // The expected number of bytes has been received and the file stream is closed.

            // Send a final true response to FileClient to indicate successful receipt.
            output.writeBoolean(true);
            output.flush();

            // Notify the GUI that the file transfer has completed successfully.
            // Pass the filename and the location where the file was saved.
            listener.completed(fileName, partialFile);


        } catch (Exception e) {

            // ERROR HANDLING AND CLEANUP
            // If a destination file was created, attempt to delete it.
            // This prevents an incomplete file from being left behind after a failed transfer.
            if (fileCreated && partialFile != null) {
                try {

                    // Delete the incomplete destination file if it exists.
                    Files.deleteIfExists(partialFile);

                } catch (IOException ignored) {

                    // Ignore cleanup errors so the original transfer error
                    // can still be reported.
                }
            }

            // Notify the GUI that the transfer failed.
            listener.failed(
                    fileName,

                    // Use the exception message if available.
                    // Otherwise, use the exception's string representation.
                    e.getMessage() == null ? e.toString() : e.getMessage(),

                    // Indicate whether the user had approved the transfer before failure.
                    approved
            );
        }
    }


    // CLOSE METHOD
    // Overrides AutoCloseable's close() method.
    // Called when LANShare needs to stop the receiver and release its resources.
    @Override
    public synchronized void close() {

        // Mark the receiver as stopped.
        // This causes the acceptor's while loop to terminate.
        running = false;

        // Close the server socket if it has been initialized.
        try {
            if (server != null) {
                server.close();
            }

        } catch (IOException ignored) {

            // Ignore errors during shutdown.
        }

        // Stop accepting new worker tasks and attempt to interrupt running tasks.
        workers.shutdownNow();
    }

    private static Path uniquePath(Path folder, String fileName) {

        String base = fileName;
        String extension = "";

        int dot = fileName.lastIndexOf('.');
        if (dot > 0) {
            base = fileName.substring(0, dot);
            extension = fileName.substring(dot);
        }

        Path candidate = folder.resolve("received_" + fileName).normalize();
        int counter = 1;

        while (Files.exists(candidate)) {
            candidate = folder.resolve(
                    "received_" + base + " (" + counter + ")" + extension
            ).normalize();
            counter++;
        }

        return candidate;
    }
}
