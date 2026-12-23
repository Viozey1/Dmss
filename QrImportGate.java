package com.bulutkamera.qr;

import java.util.regex.Pattern;

/** Clean-room routing gate. Does not decrypt or redeem a proprietary device card. */
public final class QrImportGate {
    private static final int MAX_INPUT_LENGTH = 8192;
    // Conservative local UI policy, not a claimed Dahua serial format specification.
    private static final Pattern SERIAL_CANDIDATE = Pattern.compile("[A-Za-z0-9]{8,32}");
    public enum Mode { PHYSICAL_DEVICE_LABEL, DMSS_CARD_OR_SHARE }
    public enum Route { CONFIRM_SERIAL, AUTHORIZED_IMPORT_REQUIRED, INVALID }

    public static final class Result {
        private final Route route;
        private final String candidate;
        private Result(Route route, String candidate) {
            this.route = route;
            this.candidate = candidate;
        }
        public Route route() { return route; }
        /** May be non-null only in explicitly selected physical-label mode. */
        public String serialCandidate() { return candidate; }
        /** Never include scanned content or identifiers in logs. */
        @Override public String toString() { return "QrImportResult(" + route + ")"; }
    }

    private QrImportGate() {}

    public static Result route(String scannedText, Mode mode) {
        if (mode == null || scannedText == null || scannedText.length() > MAX_INPUT_LENGTH
                || scannedText.trim().isEmpty()) {
            return new Result(Route.INVALID, null);
        }
        if (mode == Mode.DMSS_CARD_OR_SHARE) {
            // The caller may offer the vendor-authorized import flow; it must not
            // parse the opaque payload as credentials or fall back to unauthenticated access.
            return new Result(Route.AUTHORIZED_IMPORT_REQUIRED, null);
        }
        String text = scannedText.trim();
        if (!SERIAL_CANDIDATE.matcher(text).matches()) {
            return new Result(Route.INVALID, null);
        }
        return new Result(Route.CONFIRM_SERIAL, text);
    }
}
