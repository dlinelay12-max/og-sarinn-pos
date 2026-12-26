package com.og.sarinn;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothSocket;
import android.content.Context;
import android.os.Build;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class ThermalPrinterHelper {
    public static final UUID SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");

    private final BluetoothAdapter bluetoothAdapter;
    private BluetoothSocket socket;
    private OutputStream outputStream;
    private String connectedAddress = "";

    public ThermalPrinterHelper(Context context) {
        BluetoothManager bm = (BluetoothManager) context.getSystemService(Context.BLUETOOTH_SERVICE);
        this.bluetoothAdapter = bm != null ? bm.getAdapter() : BluetoothAdapter.getDefaultAdapter();
    }

    public boolean isBluetoothEnabled() {
        return bluetoothAdapter != null && bluetoothAdapter.isEnabled();
    }

    public List<String> getPairedDevicesJsonList() {
        List<String> list = new ArrayList<>();
        if (bluetoothAdapter == null) return list;
        try {
            Set<BluetoothDevice> bonded = bluetoothAdapter.getBondedDevices();
            if (bonded != null) {
                for (BluetoothDevice d : bonded) {
                    String name = d.getName() != null ? d.getName().replace("\"", "\\\"") : "Unknown";
                    String addr = d.getAddress() != null ? d.getAddress() : "";
                    list.add("{\"name\":\"" + name + "\",\"address\":\"" + addr + "\"}");
                }
            }
        } catch (SecurityException ignored) {
        }
        return list;
    }

    public synchronized boolean connect(String address) throws IOException {
        if (bluetoothAdapter == null) {
            throw new IOException("Bluetooth adapter not available");
        }
        disconnect();
        BluetoothDevice device = bluetoothAdapter.getRemoteDevice(address);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                bluetoothAdapter.cancelDiscovery();
            }
        } catch (SecurityException ignored) {
        }
        BluetoothSocket tmp = device.createRfcommSocketToServiceRecord(SPP_UUID);
        tmp.connect();
        this.socket = tmp;
        this.outputStream = tmp.getOutputStream();
        this.connectedAddress = address;
        return true;
    }

    public synchronized void disconnect() {
        try {
            if (outputStream != null) outputStream.close();
        } catch (IOException ignored) {
        }
        try {
            if (socket != null) socket.close();
        } catch (IOException ignored) {
        }
        outputStream = null;
        socket = null;
        connectedAddress = "";
    }

    public boolean isConnected() {
        return socket != null && socket.isConnected() && outputStream != null;
    }

    public String getConnectedAddress() {
        return isConnected() ? connectedAddress : "";
    }

    public synchronized void printText(String text) throws IOException {
        if (!isConnected()) {
            throw new IOException("Printer not connected");
        }
        byte[] init = new byte[]{0x1B, 0x40};
        outputStream.write(init);
        outputStream.write(text.getBytes("UTF-8"));
        outputStream.write(new byte[]{0x0A, 0x0A, 0x1D, 0x56, 0x42, 0x00});
        outputStream.flush();
    }
}
