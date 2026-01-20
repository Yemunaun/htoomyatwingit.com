
package com.myproject.bluetoothkeyboard;


import android.Manifest;
import android.bluetooth.*;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import java.io.*;
import java.util.*;

public class MainActivity extends AppCompatActivity {

    private static final UUID MY_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private BluetoothAdapter bluetoothAdapter;
    private BluetoothSocket socket;
    private TextView status;
    private EditText receivedText, inputText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        status = findViewById(R.id.status);
        receivedText = findViewById(R.id.receivedText);
        inputText = findViewById(R.id.inputText);
        Button btnServer = findViewById(R.id.btnServer);
        Button btnConnect = findViewById(R.id.btnConnect);
        Button btnSend = findViewById(R.id.btnSend);

        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();

        // Permission တောင်းခြင်း
        requestPermissions();

        // Server အဖြစ်ဖွင့်လှစ်ခြင်း (ဖုန်း A အတွက်)
        btnServer.setOnClickListener(v -> startServer());

        // Client အဖြစ် ချိတ်ဆက်ခြင်း (ဖုန်း B အတွက်)
        btnConnect.setOnClickListener(v -> showDeviceList());

        // စာပို့ခြင်း
        btnSend.setOnClickListener(v -> sendMessage(inputText.getText().toString()));
    }

    private void requestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ActivityCompat.requestPermissions(this, new String[]{
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
            }, 101);
        }
    }

    private void startServer() {
        new Thread(() -> {
            try {
                if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) return;
                
                BluetoothServerSocket serverSocket = bluetoothAdapter.listenUsingRfcommWithServiceRecord("BT_KEY", MY_UUID);
                updateUI("Server Started. Waiting for client...");
                socket = serverSocket.accept();
                updateUI("Connected as Server!");
                startListening();
            } catch (Exception e) {
                updateUI("Server Error: " + e.getMessage());
            }
        }).start();
    }

    private void showDeviceList() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) return;
        
        Set<BluetoothDevice> pairedDevices = bluetoothAdapter.getBondedDevices();
        if (pairedDevices.size() > 0) {
            final List<BluetoothDevice> devices = new ArrayList<>(pairedDevices);
            String[] names = new String[devices.size()];
            for (int i = 0; i < devices.size(); i++) names[i] = devices.get(i).getName();

            new android.app.AlertDialog.Builder(this)
                .setTitle("Select Server Device")
                .setItems(names, (dialog, which) -> connectToServer(devices.get(which)))
                .show();
        } else {
            Toast.makeText(this, "Please pair devices in Settings first!", Toast.LENGTH_SHORT).show();
        }
    }

    private void connectToServer(BluetoothDevice device) {
        new Thread(() -> {
            try {
                if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) return;
                socket = device.createRfcommSocketToServiceRecord(MY_UUID);
                socket.connect();
                updateUI("Connected to Server!");
                startListening();
            } catch (Exception e) {
                updateUI("Connection Failed: " + e.getMessage());
            }
        }).start();
    }

    private void startListening() {
        new Thread(() -> {
            try (InputStream is = socket.getInputStream()) {
                byte[] buffer = new byte[1024];
                while (true) {
                    int bytes = is.read(buffer);
                    String msg = new String(buffer, 0, bytes);
                    runOnUiThread(() -> receivedText.append(msg + "\n"));
                }
            } catch (Exception e) {
                updateUI("Disconnected.");
            }
        }).start();
    }

    private void sendMessage(String msg) {
        if (socket == null || !socket.isConnected()) return;
        new Thread(() -> {
            try {
                socket.getOutputStream().write(msg.getBytes());
                runOnUiThread(() -> inputText.setText(""));
            } catch (Exception e) {
                updateUI("Send Failed.");
            }
        }).start();
    }

    private void updateUI(String msg) {
        runOnUiThread(() -> status.setText(msg));
    }
}
