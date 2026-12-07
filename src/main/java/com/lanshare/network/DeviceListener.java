package com.lanshare.network;

public interface DeviceListener {
    void onDeviceDiscovered(Device device);
    void onDeviceRemoved(String deviceId);
}
