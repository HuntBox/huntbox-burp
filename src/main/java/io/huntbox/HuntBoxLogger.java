package io.huntbox;

import burp.api.montoya.MontoyaApi;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class HuntBoxLogger {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private HuntBoxLogger() {}

    public static void info(MontoyaApi api, String message) {
        if (api != null && message != null) {
            String timestamp = LocalDateTime.now().format(FORMATTER);
            api.logging().logToOutput("[" + timestamp + "] [INFO] " + message);
        }
    }

    public static void error(MontoyaApi api, String message) {
        if (api != null && message != null) {
            String timestamp = LocalDateTime.now().format(FORMATTER);
            api.logging().logToError("[" + timestamp + "] [ERROR] " + message);
        }
    }

}