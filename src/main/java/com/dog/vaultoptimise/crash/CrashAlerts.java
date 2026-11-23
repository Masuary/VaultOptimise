package com.dog.vaultoptimise.crash;

import com.dog.vaultoptimise.config.CommonConfig;
import com.mojang.logging.LogUtils;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.slf4j.Logger;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.regex.Pattern;

public final class CrashAlerts {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Path CRASH_REPORT_DIRECTORY = Path.of("crash-reports");
    private static final Pattern WEBHOOK_URL_PATTERN = Pattern.compile("^https://discord\\.com/api/webhooks/\\d+/[-_A-Za-z0-9]+$");
    private static final int HTTP_NO_CONTENT = 204;
    private static final int HTTP_OK = 200;

    private CrashAlerts() {
    }

    public static boolean isValidWebhookUrl(String url) {
        return WEBHOOK_URL_PATTERN.matcher(url).matches();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        String webhookUrl = CommonConfig.VALUES.webhookUrl.get();
        new Thread(() -> {
            boolean isCrash = event.getServer().isRunning();
            if (!isCrash) {
                return;
            }
            if (CommonConfig.VALUES.pingOnCrash.get()) {
                sendDiscordMessage(CommonConfig.VALUES.pingMention.get(), webhookUrl);
            }
            String serverName = CommonConfig.VALUES.crashServerName.get().trim();
            sendDiscordMessage(serverName.isEmpty() ? "Server crash detected." : "Server crash detected on " + serverName + ".", webhookUrl);
            File crashReport = findLatestCrashReport();
            if (crashReport != null && crashReport.exists()) {
                sendDiscordFile(serverName.isEmpty() ? "Crash report attached." : "Crash report for " + serverName + " attached.", crashReport, webhookUrl);
            } else {
                sendDiscordMessage("Crash report file not found", webhookUrl);
            }
        }).start();
    }

    private static File findLatestCrashReport() {
        File directory = CRASH_REPORT_DIRECTORY.toFile();
        File[] reports = directory.isDirectory() ? directory.listFiles((parent, name) -> name.endsWith(".txt")) : null;
        if (reports == null) {
            return null;
        }
        return Arrays.stream(reports).max(Comparator.comparingLong(File::lastModified)).orElse(null);
    }

    static String toJsonContent(String message) {
        String escaped = message.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
        return "{\"content\":\"" + escaped + "\"}";
    }

    private static void sendDiscordMessage(String message, String webhookUrl) {
        try {
            HttpURLConnection connection = (HttpURLConnection) new URL(webhookUrl).openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setDoOutput(true);
            try (OutputStream outputStream = connection.getOutputStream()) {
                outputStream.write(toJsonContent(message).getBytes(StandardCharsets.UTF_8));
            }
            int responseCode = connection.getResponseCode();
            if (responseCode != HTTP_NO_CONTENT) {
                LOGGER.error("Failed to send message to Discord. Response code: {}", responseCode);
            }
        } catch (IOException exception) {
            LOGGER.error("Failed to send message to Discord", exception);
        }
    }

    private static void sendDiscordFile(String message, File file, String webhookUrl) {
        try {
            String boundary = "------------------------" + System.currentTimeMillis();
            HttpURLConnection connection = (HttpURLConnection) new URL(webhookUrl).openConnection();
            connection.setDoOutput(true);
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
            String header = "--" + boundary + "\r\n"
                    + "Content-Disposition: form-data; name=\"content\"\r\n\r\n"
                    + message + "\r\n"
                    + "--" + boundary + "\r\n"
                    + "Content-Disposition: form-data; name=\"file\"; filename=\"" + file.getName() + "\"\r\n"
                    + "Content-Type: text/plain\r\n\r\n";
            try (OutputStream outputStream = connection.getOutputStream()) {
                outputStream.write(header.getBytes(StandardCharsets.UTF_8));
                Files.copy(file.toPath(), outputStream);
                outputStream.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
            }
            int responseCode = connection.getResponseCode();
            if (responseCode == HTTP_OK) {
                LOGGER.info("Crash report sent successfully.");
                return;
            }
            LOGGER.error("Failed to send crash report. Response code: {}", responseCode);
            try (InputStream errorStream = connection.getErrorStream()) {
                if (errorStream != null) {
                    LOGGER.error("Discord error response: {}", new String(errorStream.readAllBytes(), StandardCharsets.UTF_8));
                }
            }
        } catch (IOException exception) {
            LOGGER.error("Failed to send crash report to Discord", exception);
        }
    }
}
