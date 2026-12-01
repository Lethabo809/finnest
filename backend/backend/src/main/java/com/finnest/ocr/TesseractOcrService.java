package com.finnest.ocr;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

@Component
public class TesseractOcrService implements OcrService {

    @Override
    public String extractText(byte[] data, String contentType) {
        Path dir = null;
        try {
            dir = Files.createTempDirectory("finnest-ocr");
            Path image;
            if ("application/pdf".equals(contentType)) {
                Path pdf = dir.resolve("in.pdf");
                Files.write(pdf, data);
                run(List.of("pdftoppm", "-r", "200", "-png", "-f", "1", "-l", "1",
                        pdf.toString(), dir.resolve("page").toString()));
                try (Stream<Path> files = Files.list(dir)) {
                    image = files
                            .filter(p -> p.getFileName().toString().startsWith("page"))
                            .findFirst()
                            .orElseThrow(() -> new IllegalStateException("PDF produced no page image"));
                }
            } else {
                String ext = "image/png".equals(contentType) ? ".png" : ".jpg";
                image = dir.resolve("in" + ext);
                Files.write(image, data);
            }
            return run(List.of("tesseract", image.toString(), "stdout", "-l", "eng"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            deleteQuietly(dir);
        }
    }

    private String run(List<String> command) throws IOException {
        Process process = new ProcessBuilder(command)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start();
        String out = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        try {
            if (!process.waitFor(60, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new IllegalStateException(command.get(0) + " timed out");
            }
        } catch (InterruptedException e) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new IllegalStateException(command.get(0) + " interrupted");
        }
        if (process.exitValue() != 0) {
            throw new IllegalStateException(command.get(0) + " failed with exit code " + process.exitValue());
        }
        return out;
    }

    private void deleteQuietly(Path dir) {
        if (dir == null) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        } catch (IOException ignored) {
        }
    }
}
