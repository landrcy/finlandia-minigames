package io.github.landrcy.finlandia.client;

import io.github.landrcy.finlandia.FinlandiaMod;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure-Java zero-dependency TCP reverse tunnel implementing the open-source {@code bore}
 * protocol ({@code bore.pub:7835}). Used as an automatic fallback whenever UDP/QUIC ({@code e4mc})
 * is blocked by a firewall/NAT or fails to assign a domain — works on Windows, macOS &amp; Linux
 * with zero native binaries!
 */
public final class BoreTcpTunnel {

    private static final String DEFAULT_HOST = "bore.pub";
    private static final int CONTROL_PORT = 7835;
    private static final Pattern HELLO_PORT = Pattern.compile("\"Hello\"\\s*:\\s*(\\d+)");
    private static final Pattern CONN_UUID = Pattern.compile("\"Connection\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern ERROR_MSG = Pattern.compile("\"Error\"\\s*:\\s*\"([^\"]+)\"");

    private final int localPort;
    private final String relayHost;
    private final Consumer<String> onPublicAddress;
    private final Consumer<String> onError;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile Socket controlSocket;
    private volatile ExecutorService pool;
    private volatile String assignedAddress = "";

    public BoreTcpTunnel(int localPort, Consumer<String> onPublicAddress, Consumer<String> onError) {
        this.localPort = localPort;
        this.relayHost = DEFAULT_HOST;
        this.onPublicAddress = onPublicAddress;
        this.onError = onError;
    }

    public boolean isRunning() {
        return running.get();
    }

    public String getAssignedAddress() {
        return assignedAddress;
    }

    public void startAsync() {
        if (!running.compareAndSet(false, true)) {
            return;
        }
        pool = Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r, "finlandia-tcp-relay");
            t.setDaemon(true);
            return t;
        });
        Thread ctrl = new Thread(this::runControlLoop, "finlandia-tcp-relay-ctrl");
        ctrl.setDaemon(true);
        ctrl.start();
    }

    public void stop() {
        running.set(false);
        assignedAddress = "";
        Socket sock = controlSocket;
        controlSocket = null;
        if (sock != null) {
            try {
                sock.close();
            } catch (IOException ignored) {
            }
        }
        ExecutorService exec = pool;
        pool = null;
        if (exec != null) {
            exec.shutdownNow();
        }
    }

    private void runControlLoop() {
        try {
            Socket sock = new Socket();
            sock.connect(new InetSocketAddress(relayHost, CONTROL_PORT), 7000);
            sock.setTcpNoDelay(true);
            sock.setKeepAlive(true);
            this.controlSocket = sock;

            OutputStream out = sock.getOutputStream();
            InputStream in = sock.getInputStream();

            // Send Hello(0) requesting an ephemeral public TCP port
            writeNullDelimited(out, "{\"Hello\":0}");

            while (running.get() && !sock.isClosed()) {
                String msg = readNullDelimited(in);
                if (msg == null) {
                    break;
                }
                if (msg.contains("\"Heartbeat\"")) {
                    continue;
                }
                Matcher hm = HELLO_PORT.matcher(msg);
                if (hm.find()) {
                    int publicPort = Integer.parseInt(hm.group(1));
                    assignedAddress = relayHost + ":" + publicPort;
                    FinlandiaMod.LOGGER.info("[Finlandia TCP Relay] Assigned public address: {}", assignedAddress);
                    if (onPublicAddress != null) {
                        onPublicAddress.accept(assignedAddress);
                    }
                    continue;
                }
                Matcher cm = CONN_UUID.matcher(msg);
                if (cm.find()) {
                    String uuid = cm.group(1);
                    ExecutorService exec = this.pool;
                    if (exec != null && !exec.isShutdown()) {
                        exec.submit(() -> bridgeIncomingGuest(uuid));
                    }
                    continue;
                }
                Matcher em = ERROR_MSG.matcher(msg);
                if (em.find()) {
                    String err = em.group(1);
                    FinlandiaMod.LOGGER.warn("[Finlandia TCP Relay] Server error: {}", err);
                    if (onError != null) {
                        onError.accept("TCP relay error: " + err);
                    }
                    break;
                }
            }
        } catch (Exception e) {
            if (running.get()) {
                FinlandiaMod.LOGGER.warn("[Finlandia TCP Relay] Failed: {}", e.getMessage());
                if (onError != null) {
                    onError.accept("TCP relay unavailable: " + e.getMessage());
                }
            }
        } finally {
            stop();
        }
    }

    private void bridgeIncomingGuest(String uuid) {
        Socket remote = null;
        Socket local = null;
        try {
            remote = new Socket();
            remote.connect(new InetSocketAddress(relayHost, CONTROL_PORT), 6000);
            remote.setTcpNoDelay(true);
            writeNullDelimited(remote.getOutputStream(), "{\"Accept\":\"" + uuid + "\"}");

            local = new Socket();
            local.connect(new InetSocketAddress("127.0.0.1", localPort), 4000);
            local.setTcpNoDelay(true);

            final Socket rSock = remote;
            final Socket lSock = local;
            Thread pumpBack = new Thread(() -> pipeBytes(lSock, rSock), "finlandia-tcp-pipe");
            pumpBack.setDaemon(true);
            pumpBack.start();

            pipeBytes(rSock, lSock);
        } catch (Exception ignored) {
        } finally {
            closeQuietly(remote);
            closeQuietly(local);
        }
    }

    private static void pipeBytes(Socket src, Socket dst) {
        byte[] buf = new byte[16384];
        try {
            InputStream in = src.getInputStream();
            OutputStream out = dst.getOutputStream();
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                out.flush();
            }
        } catch (IOException ignored) {
        } finally {
            closeQuietly(src);
            closeQuietly(dst);
        }
    }

    private static void writeNullDelimited(OutputStream out, String json) throws IOException {
        out.write(json.getBytes(StandardCharsets.UTF_8));
        out.write(0);
        out.flush();
    }

    private static String readNullDelimited(InputStream in) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream(128);
        int b;
        while ((b = in.read()) != -1) {
            if (b == 0) {
                return baos.toString(StandardCharsets.UTF_8);
            }
            if (baos.size() < 4096) {
                baos.write(b);
            }
        }
        return baos.size() > 0 ? baos.toString(StandardCharsets.UTF_8) : null;
    }

    private static void closeQuietly(Socket s) {
        if (s != null) {
            try {
                s.close();
            } catch (IOException ignored) {
            }
        }
    }
}
