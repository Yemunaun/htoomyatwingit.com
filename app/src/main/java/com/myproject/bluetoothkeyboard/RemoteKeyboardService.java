package com.myproject.bluetoothkeyboard;

import android.inputmethodservice.InputMethodService;
import android.view.View;
import android.view.inputmethod.InputConnection;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothServerSocket;
import android.bluetooth.BluetoothSocket;
import java.io.InputStream;
import java.util.UUID;

public class RemoteKeyboardService extends InputMethodService {
    private static final UUID MY_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private BluetoothSocket socket;

    @Override
    public void onCreate() {
        super.onCreate();
        startBluetoothServer();
    }

    private void startBluetoothServer() {
        new Thread(() -> {
            try {
                BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
                BluetoothServerSocket serverSocket = adapter.listenUsingRfcommWithServiceRecord("RemoteKey", MY_UUID);
                while (true) {
                    socket = serverSocket.accept();
                    listenForData();
                }
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    private void listenForData() {
        try (InputStream is = socket.getInputStream()) {
            byte[] buffer = new byte[1024];
            while (true) {
                int bytes = is.read(buffer);
                String msg = new String(buffer, 0, bytes);
                
                // စာသားကို Note app ထဲသို့ ရိုက်ထည့်ပေးခြင်း
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) {
                    ic.commitText(msg, 1);
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    @Override
    public View onCreateInputView() {
        // Keyboard နေရာမှာ အလွတ်ပြထားမည် သို့မဟုတ် "Remote Connected" ဟု ရေးထားနိုင်သည်
        return new View(this);
    }
}
