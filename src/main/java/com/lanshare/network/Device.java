package com.lanshare.network;

public class Device {
    private final String deviceId;
    private volatile String deviceName;
    private volatile String ipAddress;
    private volatile long lastSeen;

    public Device(String deviceId, String deviceName, String ipAddress) {
        this.deviceId = deviceId;
        this.deviceName = deviceName;
        this.ipAddress = ipAddress;
        this.lastSeen = System.currentTimeMillis();
    }

    public void updateLastSeen() {
        this.lastSeen = System.currentTimeMillis();
    }

    public long getLastSeen() {
        return lastSeen;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public String getDeviceName() {
        return deviceName;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void updateDeviceInfo(String deviceName, String ipAddress) {
        this.deviceName = deviceName;
        this.ipAddress = ipAddress;
        updateLastSeen();
    }
}
