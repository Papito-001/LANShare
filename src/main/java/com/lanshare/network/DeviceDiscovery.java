
package com.lanshare.network;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class DeviceDiscovery {

    private static final int DISCOVERY_PORT = 5002;
    private static final long DEVICE_TIMEOUT = 10_000;

    private Thread listenerThread;
    private Thread broadcastThread;
    private Thread cleanupThread;

    private volatile DeviceListener listener;
    private volatile DatagramSocket socket;
    private volatile boolean running = false;

    private final String deviceId;
    private final String deviceName;

    private final Map<String, Device> discoveredDevices =
            new ConcurrentHashMap<>();

    public DeviceDiscovery() throws IOException {
        this.deviceId = UUID.randomUUID().toString();
        this.deviceName = InetAddress.getLocalHost()
                .getHostName().replace("|", "-");
    }

    // Starts all network services
    public synchronized void start() throws IOException {

        if (running) {
            return;
        }

        socket = new DatagramSocket(DISCOVERY_PORT);
        running = true;

        listenerThread = new Thread(() -> listenForDevices());
        broadcastThread = new Thread(() -> broadcastLoop());
        cleanupThread = new Thread(() -> cleanupLoop());

        listenerThread.setDaemon(true);
        broadcastThread.setDaemon(true);
        cleanupThread.setDaemon(true);

        listenerThread.start();
        broadcastThread.start();
        cleanupThread.start();
    }

    // Listens for other devices
    private void listenForDevices() {

        byte[] buffer = new byte[1024];

        try {
            while (running && !socket.isClosed()) {

                DatagramPacket packet =
                        new DatagramPacket(buffer, buffer.length);

                socket.receive(packet);

                String senderIP =
                        packet.getAddress().getHostAddress();

                String message = new String(
                        packet.getData(),
                        0,
                        packet.getLength(),
                        StandardCharsets.UTF_8
                );

                String[] parts = message.split("\\|", -1);

                if (parts.length != 3 ||
                        !"DISCOVER".equals(parts[0]) ||
                        parts[1].isBlank() ||
                        parts[2].isBlank()) {
                    continue;
                }

                String senderId = parts[1];
                String senderName = parts[2];

                if (senderId.equals(deviceId)) {
                    continue;
                }

                Device existingDevice = discoveredDevices.get(senderId);

                if (existingDevice == null) {

                    Device device =
                            new Device(senderId, senderName, senderIP);

                    Device previous =
                            discoveredDevices.putIfAbsent(senderId, device);

                    if (previous == null) {
                        if (listener != null) {
                            listener.onDeviceDiscovered(device);
                        }
                    } else {
                        previous.updateDeviceInfo(senderName, senderIP);

                        if (listener != null) {
                            listener.onDeviceDiscovered(previous);
                        }
                    }

                } else {

                    existingDevice.updateDeviceInfo(senderName, senderIP);

                    if (listener != null) {
                        listener.onDeviceDiscovered(existingDevice);
                    }
                }
            }

        } catch (SocketException e) {
            if (running) {
                System.out.println("Discovery socket error: " + e.getMessage());
            }

        } catch (IOException e) {
            if (running) {
                System.out.println("Discovery error: " + e.getMessage());
            }
        }
    }

    // Registers the GUI listener
    public void setDeviceListener(DeviceListener listener) {
        this.listener = listener;
    }

    // Handles automatic broadcasting
    private void broadcastLoop() {

        while (running && !Thread.currentThread().isInterrupted()) {

            try {
                broadcast();
                Thread.sleep(3000);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;

            } catch (IOException e) {
                if (running) {
                    System.out.println("Broadcast error: " + e.getMessage());
                }

                try {
                    Thread.sleep(3000);
                } catch (InterruptedException interruptedException) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    // Handles automatic device cleanup
    private void cleanupLoop() {

        while (running && !Thread.currentThread().isInterrupted()) {

            removeInactiveDevices();

            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    // Sends a discovery broadcast
    public void broadcast() throws IOException {

        try (DatagramSocket broadcastSocket = new DatagramSocket()) {

            broadcastSocket.setBroadcast(true);

            String message =
                    "DISCOVER|" + deviceId + "|" + deviceName;

            byte[] data = message.getBytes(StandardCharsets.UTF_8);

            InetAddress broadcastAddress =
                    InetAddress.getByName("255.255.255.255");

            DatagramPacket packet = new DatagramPacket(
                    data,
                    data.length,
                    broadcastAddress,
                    DISCOVERY_PORT
            );

            broadcastSocket.send(packet);
        }
    }

    // Stops all network services
    public synchronized void stop() {

        running = false;

        if (socket != null && !socket.isClosed()) {
            socket.close();
        }

        if (listenerThread != null) {
            listenerThread.interrupt();
        }

        if (broadcastThread != null) {
            broadcastThread.interrupt();
        }

        if (cleanupThread != null) {
            cleanupThread.interrupt();
        }
    }

    // Removes devices that have not been seen recently
    public void removeInactiveDevices() {

        long currentTime = System.currentTimeMillis();

        for (Map.Entry<String, Device> entry :
                discoveredDevices.entrySet()) {

            Device device = entry.getValue();

            long timeElapsed =
                    currentTime - device.getLastSeen();

            if (timeElapsed > DEVICE_TIMEOUT) {

                boolean removed = discoveredDevices.remove(
                        entry.getKey(),
                        device
                );

                if (removed && listener != null) {
                    listener.onDeviceRemoved(device.getDeviceId());
                }
            }
        }
    }

    // Returns a snapshot of discovered devices
    public Map<String, Device> getDiscoveredDevices() {
        return new HashMap<>(discoveredDevices);
    }

    // Finds a device using its ID
    public Device getDeviceById(String deviceId) {

        if (deviceId == null) {
            return null;
        }

        return discoveredDevices.get(deviceId);
    }

    // Sends a file to a discovered device
    public boolean sendFileToDevice(String deviceId, File file) {

        Device device = getDeviceById(deviceId);

        if (device == null) {
            return false;
        }

        String ip = device.getIpAddress();

        return FileClient.sendFile(ip, 5001, file);
    }

    // Displays discovered devices in the console
    public void displayDiscoveredDevices() {

        Map<String, Device> devices = getDiscoveredDevices();

        if (devices.isEmpty()) {
            System.out.println("No devices discovered.");
            return;
        }

        for (Device device : devices.values()) {

            System.out.println("Device ID: " + device.getDeviceId());
            System.out.println("Device Name: " + device.getDeviceName());
            System.out.println("IP Address: " + device.getIpAddress());
        }
    }

    // Standalone testing
    public static void main(String[] args) throws IOException {

        DeviceDiscovery discovery = new DeviceDiscovery();

        discovery.start();

        System.out.println("Device discovery is running.");
        System.out.println("Type exit to stop.");

        Scanner scanner = new Scanner(System.in);

        while (!scanner.nextLine().equalsIgnoreCase("exit")) {
            discovery.displayDiscoveredDevices();
        }

        discovery.stop();
        System.out.println("Device discovery stopped.");
    }
}
