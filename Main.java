import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Worker;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.layout.VBox;
import javafx.scene.web.WebView;
import javafx.stage.Stage;
import netscape.javascript.JSObject;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import javafx.scene.layout.Priority;

public class Main extends Application {

    private WebView webView;
    private JSObject jsWindow;

    private Socket socket;
    private InputStream in;
    private volatile boolean connected = false;

    @Override
    public void start(Stage stage) {
        webView = new WebView();

        VBox root = new VBox();
        root.setPadding(Insets.EMPTY);
        VBox.setVgrow(webView, Priority.ALWAYS);
        root.getChildren().add(webView);
        Scene scene = new Scene(root, 900, 700);
        stage.setScene(scene);
        stage.setTitle("WebView TCP Client");
        stage.show();

        String url = new java.io.File("index.html").toURI().toString();
        webView.getEngine().load(url);

        webView.getEngine().getLoadWorker().stateProperty().addListener((obs, oldState, newState) -> {
            if (newState == Worker.State.SUCCEEDED) {
                jsWindow = (JSObject) webView.getEngine().executeScript("window");
                jsWindow.setMember("javaApp", this);
            }
        });
    }

    // === Called from HTML to connect ===
    public void connectFromHtml(String ip, String portStr) {
        int port;
        try {
            port = Integer.parseInt(portStr.trim());
        } catch (NumberFormatException e) {
            updateConnectionStatus(false, "Invalid port number");
            return;
        }

        new Thread(() -> {
            try {
                socket = new Socket(ip, port);
                in = socket.getInputStream();
                connected = true;

                updateConnectionStatus(true, "Connected to " + ip + ":" + port);

                startReceiving();

            } catch (Exception e) {
                e.printStackTrace();
                updateConnectionStatus(false, "Connection failed: " + e.getMessage());
            }
        }).start();
    }

    // === Called from HTML to disconnect ===
    public void disconnectFromHtml() {
        connected = false;
        new Thread(() -> {
            try {
                if (socket != null && !socket.isClosed()) {
                    socket.close();
                }
                updateConnectionStatus(false, "Disconnected");
            } catch (Exception e) {
                updateConnectionStatus(false, "Disconnect error: " + e.getMessage());
            }
        }).start();
    }

    private void updateConnectionStatus(boolean isConnected, String message) {
        Platform.runLater(() -> {
            if (jsWindow != null) {
                jsWindow.call("onConnectionStatusChanged", isConnected, message);
            }
        });
    }

  
private void startReceiving() {
    try {
        byte[] buffer = new byte[1024];
        int bytesRead;

        while (connected && (bytesRead = in.read(buffer)) != -1) {
            System.out.println("Bytes read: " + bytesRead);

            if (bytesRead < 6) {
                System.out.println("Received less than 6 bytes, ignoring.");
                continue;
            }

            // Extract Message ID from buffer (4th byte)
            int messageId = buffer[3] & 0xFF;
            System.out.println("Message ID: " + Integer.toHexString(messageId));

            // Perform operations based on Message ID
            switch (messageId) {
                case 0x44:  // Position Value
                    handlePositionData(buffer);
                    break;

                case 0x49:  // Temperature Status
                    handleTemperatureData(buffer);
                    break;

                case 0x45:  // Velocity
                    handleVelocityData(buffer);
                    break;

                case 0x41:  // Homing
                    handleHomingData(buffer);
                    break;

                // Add cases for other message IDs as necessary
                default:
                    System.out.println("Unknown message ID: " + Integer.toHexString(messageId));
                    break;
            }
        }
    } catch (Exception e) {
        e.printStackTrace();
        updateConnectionStatus(false, "Connection lost: " + e.getMessage());
    } finally {
        connected = false;
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (Exception e) {
            // Ignore
        }
        updateConnectionStatus(false, "Disconnected");
    }
}

// Handle Position Data
private void handlePositionData(byte[] buffer) {
    if (buffer.length >= 9) {
        int byte1 = buffer[5] & 0xFF;
        int byte2 = buffer[6] & 0xFF;
        int byte3 = buffer[7] & 0xFF;
        int byte4 = buffer[8] & 0xFF;

        int positionValue = (byte1 << 24) | (byte2 << 16) | (byte3 << 8) | byte4;
        System.out.println("Position Value (Hex): " + Integer.toHexString(positionValue));
        System.out.println("Position Value (Decimal): " + positionValue);

        float scaledPositionValue = positionValue / 1000.0f;
        System.out.println("Position Value (Scaled, Degrees): " + scaledPositionValue);

        Platform.runLater(() -> {
            if (jsWindow != null) {
                jsWindow.call("Rposition", scaledPositionValue);  // Send to JS
            }
        });
    }
}

// Handle Temperature Data
private void handleTemperatureData(byte[] buffer) {
    if (buffer.length >= 7) {
        int highByte = buffer[5] & 0xFF;  // MSB
        int lowByte = buffer[6] & 0xFF;   // LSB

        short temperature = (short) ((highByte << 8) | lowByte);
        System.out.println("Received Temperature (Hex): " + Integer.toHexString(temperature));
        System.out.println("Temperature (Celsius): " + temperature);

        Platform.runLater(() -> {
            if (jsWindow != null) {
                jsWindow.call("TemperatureStatus", (float) temperature);  // Send to JS
            }
        });
    }
}

// Handle Velocity Data
private void handleVelocityData(byte[] buffer) {
    if (buffer.length >= 6) {
        // Assuming the velocity is stored in byte 5
        int velocityByte = buffer[5] & 0xFF;
        float velocityValue = (float) velocityByte;  // Convert the byte to float if necessary

        System.out.println("Velocity (Raw): " + Integer.toHexString(velocityByte));
        System.out.println("Velocity (Scaled): " + velocityValue);

        // Send the velocity value to JavaScript
        Platform.runLater(() -> {
            if (jsWindow != null) {
                jsWindow.call("velocity", velocityValue);  // Send to JS
            }
        });
    }
}

// Handle Homing Data
private void handleHomingData(byte[] buffer) {
    if (buffer.length >= 6) {
        // Assuming homing status is a single byte (buffer[5])
        int homingStatusByte = buffer[5] & 0xFF;

        System.out.println("Homing Status (Raw): " + Integer.toHexString(homingStatusByte));
        
        // Depending on the homing status byte, you may want to treat it differently:
        // e.g., 0x00 might mean 'not homed', 0x01 could mean 'homed successfully'
        String homingStatus = (homingStatusByte == 0x01) ? "Homed successfully" : "Not homed";

        System.out.println("Homing Status: " + homingStatus);

        // Send homing status to JavaScript
        Platform.runLater(() -> {
            if (jsWindow != null) {
                jsWindow.call("Homingfn", homingStatus);  // Send to JS (could be a string or status code)
            }
        });
    }
}

    // SEND DYNAMIC PACKET START
public void sendVelocityDynamicPacket(int value) {
    // Validate input range
    if (value < 0 || value > 255) {
        updateConnectionStatus(false, "Invalid input value: " + value);
        return;
    }

    if (socket != null && !socket.isClosed() && connected) {
        new Thread(() -> {
            try {
                byte dynamicByte = (byte) value;

                byte[] packet = new byte[8];
                packet[0] = (byte) 0xBB;  // Start byte
                packet[1] = 0x01;
                packet[2] = 0x05;
                packet[3] = 0x23;
                packet[4] = 0x01;
                packet[5] = dynamicByte;  // Dynamic value from input (6th byte)

                // Compute XOR of bytes 1–5 (index 1 to 5)
                byte xor = 0;
                for (int i = 1; i <= 5; i++) {
                    xor ^= packet[i];
                }
                packet[6] = xor;          // 7th byte: XOR checksum
                packet[7] = (byte) 0xCC;  // End byte

                // Send packet
                OutputStream out = socket.getOutputStream();
                out.write(packet);
                out.flush();

                System.out.println("Dynamic Velocity Packet Sent: " + bytesToHex(packet));
            } catch (Exception e) {
                e.printStackTrace();
                updateConnectionStatus(false, "Failed to send dynamic packet: " + e.getMessage());
            }
        }).start();
    } else {
        updateConnectionStatus(false, "Not connected. Cannot send packet.");
    }
}

private String bytesToHex(byte[] bytes) {
    StringBuilder sb = new StringBuilder();
    for (byte b : bytes) {
        sb.append(String.format("0x%02X ", b));
    }
    return sb.toString().trim();
}


    // SEND DYNAMIC PACKET END

    // SEND STOP PACKET START
    public void sendStopPacket() {
    if (socket != null && !socket.isClosed() && connected) {
        new Thread(() -> {
            try {
                OutputStream out = socket.getOutputStream();
                byte[] packet = new byte[]{(byte) 0xBB, 0x01, 0x05, 0x25, 0x00, 0x01, 0x20, (byte) 0xCC};
                out.write(packet);
                out.flush();
                System.out.println("Stop packet sent");
            } catch (Exception e) {
                e.printStackTrace();
                updateConnectionStatus(false, "Failed to send stop packet: " + e.getMessage());
            }
        }).start();
    } else {
        updateConnectionStatus(false, "Not connected. Cannot send stop packet.");
    }
}
    // SEND STOP PACKET END


    // SEND POSITION PACKET START

 public void Send_Position_Packet() {
    if (socket != null && !socket.isClosed() && connected) {
        new Thread(() -> {
            try {
                OutputStream out = socket.getOutputStream();
                // {(byte) 0xBB, 0x01, 0x05, 0x24, 0x00, 0x03, 0x23, (byte) 0xCC};
                byte[] packet = new byte[]{(byte) 0xBB, 0x01, 0x05, 0x24, 0x00, 0x03, 0x23, (byte) 0xCC};
                out.write(packet);
                out.flush();
                System.out.println("position packet sent");
            } catch (Exception e) {
                e.printStackTrace();
                updateConnectionStatus(false, "Failed to send stop packet: " + e.getMessage());
            }
        }).start();
    } else {
        updateConnectionStatus(false, "Not connected. Cannot send stop packet.");
    }
}
    // SEND POSITION PACKET END

    @Override
    public void stop() throws Exception {
        disconnectFromHtml();
        super.stop();
    }

    public static void main(String[] args) {
        launch();
    }
}
