package com.civicpulse.common;

import com.civicpulse.config.AppProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileStorageServiceTest {

    @TempDir
    Path tempDir;

    private FileStorageService buildService() {
        AppProperties props = new AppProperties(
                new AppProperties.JwtProperties("test-secret-01234567890123456789012345", 3600000L),
                new AppProperties.CorsProperties(List.of("http://localhost:4200")),
                new AppProperties.UploadProperties(tempDir.toString(), 5_242_880L),
                new AppProperties.AiProperties(true, "", "gemini-2.5-flash", 5000)
        );
        return new FileStorageService(props);
    }

    @Test
    void acceptsValidImageAndPdfAndRejectsSpoofedOrOversized() {
        FileStorageService service = buildService();

        MockMultipartFile validJpg = new MockMultipartFile(
                "file", "pothole.jpg", "image/jpeg",
                new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10}
        );
        Map<String, Object> stored = service.store(validJpg);
        assertThat(stored.get("fileName").toString()).endsWith(".jpg");
        assertThat(stored.get("url").toString()).startsWith("/api/uploads/");

        MockMultipartFile validPdf = new MockMultipartFile(
                "file", "cert.pdf", "application/pdf",
                "%PDF-1.7 sample".getBytes(StandardCharsets.UTF_8)
        );
        assertThat(service.store(validPdf).get("fileName").toString()).endsWith(".pdf");

        MockMultipartFile spoofedJpg = new MockMultipartFile(
                "file", "payload.jpg", "image/jpeg",
                "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8)
        );
        assertThatThrownBy(() -> service.store(spoofedJpg))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));

        MockMultipartFile badExe = new MockMultipartFile(
                "file", "malware.exe", "application/octet-stream", new byte[]{1, 2, 3}
        );
        assertThatThrownBy(() -> service.store(badExe))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));

        byte[] oversized = new byte[5_242_881];
        MockMultipartFile tooBig = new MockMultipartFile(
                "file", "huge.png", "image/png", oversized
        );
        assertThatThrownBy(() -> service.store(tooBig))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }
}
