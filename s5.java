import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Arrays;

public class s5 {

    // Simulated position and velocity
    private static final int COUNTS_PER_REV = 4096;
    private static final double RPM = 60.0; // Simulated velocity
    private static volatile long position = 0;

    public static void main(String[] args) {
        int port = 1234;

        // Start simulation thread
        startPositionSimulator();

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Server listening on port " + port + "...");

            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("New client connected: " + clientSocket.getInetAddress());

                new Thread(() -> handleClient(clientSocket)).start();
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Simulate position updates based on RPM
    private static void startPositionSimulator() {
        Thread simulator = new Thread(() -> {
            long lastTime = System.currentTimeMillis();

            while (true) {
                try {
                    Thread.sleep(100); // update every 100 ms
                } catch (InterruptedException e) {
                    break;
                }

                long now = System.currentTimeMillis();
                double deltaTimeSec = (now - lastTime) / 1000.0;
                lastTime = now;

                // Increment position based on RPM
                double revolutions = (RPM / 60.0) * deltaTimeSec;
                long increment = (long) (revolutions * COUNTS_PER_REV);

                position += increment;
            }
        });

        simulator.setDaemon(true);
        simulator.start();
    }

    private static void handleClient(Socket socket) {
        try (Socket client = socket;
             InputStream in = client.getInputStream();
             OutputStream out = client.getOutputStream()) {

            byte[] buffer = new byte[1024];
            int bytesRead;

            while ((bytesRead = in.read(buffer)) != -1) {
                byte[] received = Arrays.copyOf(buffer, bytesRead);

                System.out.print("Received (" + bytesRead + " bytes): ");
                printHex(received);

                // Check if packet is at least 8 bytes and has correct start and end bytes
                if (received.length >= 8 && received[0] == (byte) 0xBB && received[received.length - 1] == (byte) 0xCC) {
                    byte messageId = received[3];
                    byte dataByte = received[5];
                    byte[] response = null;

                    if (messageId == 0x23) {
                        switch (dataByte) {
                            case 0x0C:
                                response = new byte[]{0x22, 0x01, 0x05, 0x45, 0x00, 0x0C, 0x4D, (byte) 0xCC};
                                break;
                            case 0x18:
                                response = new byte[]{0x22, 0x01, 0x05, 0x45, 0x00, 0x18, 0x59, (byte) 0xCC};
                                break;
                            case 0x30:
                                response = new byte[]{0x22, 0x01, 0x05, 0x45, 0x00, 0x30, 0x71, (byte) 0xCC};
                                break;
                            default:
                                System.out.println("Unknown data byte for message ID 0x23: " + String.format("0x%02X", dataByte));
                        }
                    } else if (messageId == 0x21) {
                        if (dataByte == 0x01) {
                            response = new byte[]{0x22, 0x01, 0x05, 0x41, 0x00, 0x01, 0x44, (byte) 0xCC};
                        } else {
                            System.out.println("Unknown data byte for message ID 0x21: " + String.format("0x%02X", dataByte));
                        }

                    } else if (messageId == 0x24) {
                        if (dataByte == 0x03) {
                            // Specific homing packet
                            byte[] expectedPacket = new byte[]{(byte) 0xBB, 0x01, 0x05, 0x24, 0x00, 0x03, 0x23, (byte) 0xCC};
                            if (Arrays.equals(received, expectedPacket)) {
                                // Simulated position as 4 bytes
                                long pos;
                                synchronized (s4.class) {
                                    pos = position & 0xFFFFFFFFL; // mask to 4 bytes
                                }

                                byte p1 = (byte) ((pos >> 24) & 0xFF);
                                byte p2 = (byte) ((pos >> 16) & 0xFF);
                                byte p3 = (byte) ((pos >> 8) & 0xFF);
                                byte p4 = (byte) (pos & 0xFF);

                                response = new byte[]{
                                        0x22, 0x01, 0x09, 0x44, 0x00, 0x00,
                                        p1, p2, p3, p4, calculateChecksum(p1, p2, p3, p4), (byte) 0xCC
                                };
                            } else {
                                response = new byte[]{0x22, 0x01, 0x05, 0x41, 0x00, 0x02, 0x47, (byte) 0xCC};
                            }
                        } else if (dataByte == 0x04) {
                            response = new byte[]{0x22, 0x01, 0x05, 0x41, 0x00, 0x03, 0x46, (byte) 0xCC};
                        } else {
                            System.out.println("Unknown data byte for message ID 0x24: " + String.format("0x%02X", dataByte));
                        }
                    } else {
                        System.out.println("Unknown message ID: " + String.format("0x%02X", messageId));
                    }

                    if (response != null) {
                        out.write(response);
                        out.flush();
                        System.out.print("Sent response: ");
                        printHex(response);
                    } else {
                        System.out.println("No matching response found for valid packet.");
                    }

                } else {
                    System.out.println("Invalid packet format. Header or footer incorrect.");
                }
            }

            System.out.println("Client disconnected: " + client.getInetAddress());

        } catch (Exception e) {
            System.err.println("Error handling client: " + e.getMessage());
        }
    }

    // Example checksum calculation (XOR of position bytes)
    private static byte calculateChecksum(byte... data) {
        byte sum = 0;
        for (byte b : data) {
            sum ^= b;
        }
        return sum;
    }

    private static void printHex(byte[] data) {
        for (byte b : data) {
            System.out.printf("%02X ", b);
        }
        System.out.println();
    }
}
