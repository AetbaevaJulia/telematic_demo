package com.example.infrastructure.tcp;

import com.example.application.HandleBlockUseCase;
import com.example.application.HandleLoginUseCase;
import com.example.domain.model.DeviceId;
import com.example.domain.model.LoginPacket;
import com.example.domain.model.Position;
import com.example.domain.port.CredentialsVerifier;
import com.example.domain.service.Crc16;
import com.example.infrastructure.parsing.WialonIpsParser;
import com.example.infrastructure.parsing.WialonParseException;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TcpServer {

    private final WialonIpsParser parser;
    private final HandleBlockUseCase blockUseCase;
    private final CredentialsVerifier credentialsVerifier;
    private final int soTimeoutMs;

    private final ExecutorService pool = Executors.newCachedThreadPool();

    public TcpServer(WialonIpsParser parser,
                           HandleBlockUseCase blockUseCase,
                           CredentialsVerifier credentialsVerifier,
                           int soTimeoutMs) {
        this.parser = parser;
        this.blockUseCase = blockUseCase;
        this.credentialsVerifier = credentialsVerifier;
        this.soTimeoutMs = soTimeoutMs;
    }

    public void start(int port) throws IOException {
        try (ServerSocket server = new ServerSocket(port)) {
            System.out.println("Wialon IPS listening on :" + port);
            while (true) {
                Socket client = server.accept();
                pool.submit(() -> handleClient(client));
            }
        }
    }

    private void handleClient(Socket socket) {
        String deviceId = "unknown";
        try (socket;
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
             PrintWriter out = new PrintWriter(
                     new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.US_ASCII), true)) {

            socket.setSoTimeout(soTimeoutMs);

            String line;
            while ((line = in.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                System.out.println("<< " + abbreviate(line));

                if (line.startsWith("#L#")) {
                    deviceId = handleLogin(line, out);
                } else if (line.startsWith("#P#")) {
                    out.print("#AP#\r\n");
                } else if (line.startsWith("#SD#")) {
                    handleSd(line, out, deviceId);
                } else if (line.startsWith("#D#")) {
                    handleD(line, out, deviceId);
                } else if (line.startsWith("#B#")) {
                    handleB(line, out, deviceId);
                } else {
                    System.err.println("unknown packet: " + abbreviate(line));
                }
            }
        } catch (java.net.SocketTimeoutException e) {
            System.out.println("client idle timeout: " + deviceId);
        } catch (Exception e) {
            System.out.println("client error (" + deviceId + "): " + e.getMessage());
        }
    }

    // ---------------------------------------------------------------- #L#

    private String handleLogin(String line, PrintWriter out) {
        if (!Crc16.verify(line, "#L#")) {
            send(out, "#AL#10");
            return "unknown";
        }
        LoginPacket lp;
        try {
            lp = parser.parseLogin(line);
        } catch (WialonParseException e) {
            send(out, "#AL#0");
            return "unknown";
        }
        if (!credentialsVerifier.verify(lp.deviceId(), lp.password())) {
            send(out, "#AL#01");
            return "unknown";
        }
        send(out, "#AL#1");
        return lp.deviceId().value();
    }

    // ---------------------------------------------------------------- #SD#

    private void handleSd(String line, PrintWriter out, String deviceId) {
        if (!Crc16.verify(line, "#SD#")) {
            out.print("#ASD#13\r\n");
            return;
        }
        if ("unknown".equals(deviceId)) {
            out.print("#ASD#-1\r\n");
            return;
        }
        try {
            Position p = parser.parseSd(line, deviceId);
            blockUseCase.savePositions(List.of(p));
            out.print("#ASD#1\r\n");
        } catch (WialonParseException e) {
            out.print(asdCodeFor(e.kind()));
        } catch (Exception e) {
            System.err.println("save error #SD#: " + e.getMessage());
            out.print("#ASD#-1\r\n");
        }
    }

    private String asdCodeFor(WialonParseException.Kind kind) {
        return switch (kind) {
            case STRUCTURE      -> "#ASD#-1";
            case BAD_TIME       -> "#ASD#0";
            case BAD_COORDS     -> "#ASD#10";
            case BAD_MOTION     -> "#ASD#11";
            case BAD_SATELLITES -> "#ASD#12";
            default             -> "#ASD#-1";
        };
    }

    // ---------------------------------------------------------------- #D#

    private void handleD(String line, PrintWriter out, String deviceId) {
        if (!Crc16.verify(line, "#D#")) {
            out.print("#AD#16\r\n");
            return;
        }
        if ("unknown".equals(deviceId)) {
            out.print("#AD#-1\r\n");
            return;
        }
        try {
            Position p = parser.parseD(line, deviceId);
            blockUseCase.savePositions(List.of(p));
            out.print("#AD#1\r\n");
        } catch (WialonParseException e) {
            out.print(adCodeFor(e.kind()));
        } catch (Exception e) {
            System.err.println("save error #D#: " + e.getMessage());
            out.print("#AD#-1\r\n");
        }
    }

    private String adCodeFor(WialonParseException.Kind kind) {
        return switch (kind) {
            case STRUCTURE      -> "#AD#-1";
            case BAD_TIME       -> "#AD#0";
            case BAD_COORDS     -> "#AD#10";
            case BAD_MOTION     -> "#AD#11";
            case BAD_SATELLITES -> "#AD#12";
            case BAD_IO         -> "#AD#13";
            case BAD_ADC        -> "#AD#14";
            case BAD_PARAMS     -> "#AD#15";
        };
    }

    // ---------------------------------------------------------------- #B#

    private void handleB(String line, PrintWriter out, String deviceId) {
        if (!Crc16.verifyBlock(line)) {
            System.out.println("Неверная сумма");
            send(out, "#AB#0");
            return;
        }
//        if ("unknown".equals(deviceId)) {
//            send(out, "#AB#0");
//            return;
//        }
        try {
            List<Position> positions = parser.parseBlock(line, deviceId);
            if (!positions.isEmpty()) {
                blockUseCase.savePositions(positions);
            }
            send(out, "#AB#" + positions.size());
        } catch (Exception e) {
            System.err.println("save error #B#: " + e.getMessage());
            send(out, "#AB#0");
        }
    }

    private static void send(PrintWriter out, String payload) {
        out.print(payload);
        out.print("\r\n");
        out.flush();
        if (out.checkError()) {
            System.err.println("!!! send failed: " + payload + " (client disconnected)");
        } else {
            System.out.println(">> " + payload);
        }
    }

    private static String abbreviate(String s) {
        return s.length() <= 10000 ? s : s.substring(0, 100) + "...";
    }
}
