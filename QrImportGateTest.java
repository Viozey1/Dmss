package com.bulutkamera.qr;

import static com.bulutkamera.qr.QrImportGate.Mode.*;
import static com.bulutkamera.qr.QrImportGate.Route.*;

public final class QrImportGateTest {
    private static int passed;
    private static void check(boolean ok, String name) {
        if (!ok) throw new AssertionError(name);
        passed++;
        System.out.println("PASS " + name);
    }
    public static void main(String[] args) {
        String fake = "TESTONLY123456";
        QrImportGate.Result r = QrImportGate.route(fake, PHYSICAL_DEVICE_LABEL);
        check(r.route() == CONFIRM_SERIAL && fake.equals(r.serialCandidate()), "physical label candidate");
        check(!r.toString().contains(fake), "no serial in toString");
        r = QrImportGate.route(fake, DMSS_CARD_OR_SHARE);
        check(r.route() == AUTHORIZED_IMPORT_REQUIRED && r.serialCandidate() == null, "opaque card not treated as serial");
        check(QrImportGate.route("https://example.invalid/qr", PHYSICAL_DEVICE_LABEL).route() == INVALID, "url rejected as label");
        check(QrImportGate.route("", DMSS_CARD_OR_SHARE).route() == INVALID, "blank rejected");
        check(QrImportGate.route(null, PHYSICAL_DEVICE_LABEL).route() == INVALID, "null rejected");
        check(QrImportGate.route(fake, null).route() == INVALID, "no mode rejected");
        check(QrImportGate.route("A".repeat(8193), DMSS_CARD_OR_SHARE).route() == INVALID, "oversized rejected");
        check(QrImportGate.route("A\nBC123456", PHYSICAL_DEVICE_LABEL).route() == INVALID, "embedded newline rejected");
        check(QrImportGate.route("{}", DMSS_CARD_OR_SHARE).route() == AUTHORIZED_IMPORT_REQUIRED, "unknown share left opaque");
        System.out.println("All " + passed + " tests passed");
    }
}
