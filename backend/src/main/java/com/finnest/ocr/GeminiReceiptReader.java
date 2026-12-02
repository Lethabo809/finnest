package com.finnest.ocr;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Base64;
import javax.imageio.ImageIO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class GeminiReceiptReader {

    public record Reading(String text, ParsedReceipt parsed) {
    }

    private record Img(byte[] data, String mediaType) {
    }

    private static final String API_URL = "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final int MAX_EDGE = 1568;
    private static final int MAX_BYTES = 4_000_000;
    private static final ObjectMapper JSON = new ObjectMapper();

    private static final String SYSTEM = "You read photos and PDFs of shop receipts and invoices, mostly from "
            + "South Africa. Return ONLY a JSON object with no markdown and no commentary, using these keys: "
            + "retailer (store or brand name as printed, string or null), "
            + "date (purchase date as YYYY-MM-DD; dates are day/month/year; null if absent), "
            + "total (final amount paid including VAT, as a number; null if unreadable), "
            + "vat (number or null), currency (ISO code, default ZAR), payment_method (string or null), "
            + "category (one of Groceries, Fuel, Pharmacy, Electronics, Restaurants, Clothing, Other), "
            + "items (array of objects with name, quantity, price; empty array if unreadable). "
            + "Never guess: use null for anything you cannot read. "
            + "If the image is not a receipt, return {\"retailer\":null,\"total\":null}.";

    private final String apiKey;
    private final String model;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public GeminiReceiptReader(@Value("${finnest.ai.api-key:}") String apiKey,
                               @Value("${finnest.ai.model:gemini-2.5-flash}") String model) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model;
    }

    public boolean isEnabled() {
        return !apiKey.isBlank();
    }

    public Reading read(byte[] data, String contentType) throws IOException, InterruptedException {
        boolean pdf = "application/pdf".equals(contentType);
        Img img = pdf ? new Img(data, contentType) : shrink(data, contentType);

        ObjectNode body = JSON.createObjectNode();
        body.putObject("systemInstruction").putArray("parts").addObject().put("text", SYSTEM);
        ArrayNode parts = body.putArray("contents").addObject().put("role", "user").putArray("parts");
        ObjectNode inline = parts.addObject().putObject("inline_data");
        inline.put("mime_type", img.mediaType());
        inline.put("data", Base64.getEncoder().encodeToString(img.data()));
        parts.addObject().put("text", "Extract the receipt details as JSON.");
        ObjectNode gen = body.putObject("generationConfig");
        gen.put("temperature", 0);
        gen.put("responseMimeType", "application/json");
        gen.put("maxOutputTokens", 4096);

        HttpRequest req = HttpRequest.newBuilder(URI.create(API_URL + model + ":generateContent"))
                .timeout(Duration.ofSeconds(90))
                .header("x-goog-api-key", apiKey)
                .header("content-type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)))
                .build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) {
            String b = res.body() == null ? "" : res.body();
            throw new IOException("Gemini API returned " + res.statusCode() + " " + b.substring(0, Math.min(200, b.length())));
        }
        StringBuilder text = new StringBuilder();
        for (JsonNode part : JSON.readTree(res.body()).path("candidates").path(0).path("content").path("parts")) {
            text.append(part.path("text").asText(""));
        }
        return parseReading(text.toString());
    }

    static Reading parseReading(String raw) throws IOException {
        int start = raw.indexOf('{');
        int end = raw.lastIndexOf('}');
        if (start < 0 || end <= start) {
            return null;
        }
        JsonNode n = JSON.readTree(raw.substring(start, end + 1));
        String retailer = str(n, "retailer");
        if (retailer != null && retailer.length() > 120) {
            retailer = retailer.substring(0, 120);
        }
        BigDecimal total = decimal(n.get("total"));
        if (total != null && total.signum() <= 0) {
            total = null;
        }
        if (retailer == null && total == null) {
            return null;
        }
        LocalDate date = null;
        String d = str(n, "date");
        if (d != null) {
            try {
                date = LocalDate.parse(d);
            } catch (DateTimeParseException ignored) {
                date = null;
            }
        }
        String category = str(n, "category");

        StringBuilder t = new StringBuilder();
        line(t, "Retailer", retailer);
        line(t, "Date", date == null ? null : date.toString());
        line(t, "Total", total == null ? null : total.toPlainString());
        BigDecimal vat = decimal(n.get("vat"));
        line(t, "VAT", vat == null ? null : vat.toPlainString());
        line(t, "Payment", str(n, "payment_method"));
        JsonNode items = n.get("items");
        if (items != null && items.isArray() && !items.isEmpty()) {
            t.append("Items:\n");
            for (JsonNode it : items) {
                String name = str(it, "name");
                if (name == null) {
                    continue;
                }
                String qty = str(it, "quantity");
                BigDecimal price = decimal(it.get("price"));
                t.append("- ").append(qty == null ? "" : qty + " x ").append(name);
                if (price != null) {
                    t.append("  ").append(price.toPlainString());
                }
                t.append('\n');
            }
        }
        return new Reading(t.toString(), new ParsedReceipt(retailer, date, total, category));
    }

    private static void line(StringBuilder t, String label, String value) {
        if (value != null) {
            t.append(label).append(": ").append(value).append('\n');
        }
    }

    private static String str(JsonNode n, String key) {
        JsonNode v = n.get(key);
        if (v == null || v.isNull()) {
            return null;
        }
        String s = v.asText().trim();
        return s.isEmpty() ? null : s;
    }

    private static BigDecimal decimal(JsonNode v) {
        if (v == null || v.isNull()) {
            return null;
        }
        try {
            BigDecimal b = v.isNumber() ? v.decimalValue() : new BigDecimal(v.asText().replaceAll("[^0-9.\\-]", ""));
            return b.setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Img shrink(byte[] data, String contentType) throws IOException {
        BufferedImage src = ImageIO.read(new ByteArrayInputStream(data));
        if (src == null) {
            return new Img(data, contentType);
        }
        int longest = Math.max(src.getWidth(), src.getHeight());
        if (longest <= MAX_EDGE && data.length <= MAX_BYTES) {
            return new Img(data, contentType);
        }
        double scale = longest > MAX_EDGE ? (double) MAX_EDGE / longest : 1.0;
        int w = Math.max(1, (int) Math.round(src.getWidth() * scale));
        int h = Math.max(1, (int) Math.round(src.getHeight() * scale));
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, w, h);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ImageIO.write(out, "jpg", bos);
        return new Img(bos.toByteArray(), "image/jpeg");
    }
}
