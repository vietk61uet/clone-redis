package server;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;

@Component
public class RedisServer implements CommandLineRunner {
    private static HashMap<String, String> map = new HashMap<>();
    private static final String FILE_NAME = "data.txt";
    @Value("${app.port}")
    private int port;

    @Override
    public void run(String... args) throws Exception {
        RedisServer.loadFromFile();
        new Thread(() -> {
            while (true) {
                try {
                    System.out.println("Thread to save data after 60s");
                    Thread.sleep(60_000);
                    RedisServer.saveToFile();
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }
        }).start();

        ServerSocket serverSocket = new ServerSocket(Integer.valueOf(port));
        System.out.println("Start Redis at port " + Integer.valueOf(port));

        while (true) {
            Socket clientsocket = serverSocket.accept();
            new Thread(() -> RedisServer.handleClient(clientsocket)).start();
        }
    }

    public static void handleClient(Socket socket) {
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
            String line = "";

            while ((line = in.readLine()) != null) {
                String[] parts = line.trim().split(" ");
                String command = parts[0].toUpperCase();

                switch (command) {
                    case "SET":
                        System.out.println("Command SET");
                        map.put(parts[1], parts[2]);
                        break;
                    case "GET":
                        System.out.println("Command GET");
                        map.getOrDefault(map.get(parts[1]), "Not found");
                        break;
                    case "DEL":
                        System.out.println("Command DEL");
                        map.remove(parts[1]);
                        break;
                    case "EXIT":
                        System.out.println("Command EXIT");
                        socket.close();
                        break;
                    default:
                        System.out.println("ERROR: Unknown command");
                }
            }
        } catch (IOException ex) {
            System.out.println("Exception: " + ex.toString());
        }
    }

    public static void loadFromFile() {
        File file = new File(FILE_NAME);
        if (!file.exists()) return;

        try (BufferedReader br = new BufferedReader(new FileReader(FILE_NAME))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split("=", 2);
                if (parts.length == 2) {
                    map.put(parts[0], parts[1]);
                }
            }
        } catch (IOException ex) {
            System.err.println("Error loading data " + ex.getMessage());
        }
    }

    public static void saveToFile() {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(FILE_NAME))) {
            for (String key : map.keySet()) {
                bw.write(key + "=" + map.get(key));
                bw.newLine();
            }
        } catch (IOException ex) {
            System.err.println("Error saving data: " + ex.getMessage());
        }
    }
}
