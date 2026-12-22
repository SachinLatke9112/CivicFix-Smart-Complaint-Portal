package com.civicfix.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FileStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void returnsNullWhenFileIsEmpty() {
        FileStorageService service = new FileStorageService(tempDir.toString());
        MockMultipartFile emptyFile = new MockMultipartFile("photo", "", "image/png", new byte[0]);
        assertNull(service.storeImage(emptyFile));
    }

    @Test
    void storesValidPngWithUuidFilename() {
        FileStorageService service = new FileStorageService(tempDir.toString());
        MockMultipartFile validFile = new MockMultipartFile(
                "photo", "pothole.png", "image/png", new byte[]{1, 2, 3, 4}
        );

        String savedName = service.storeImage(validFile);
        assertNotNull(savedName);
        assertTrue(savedName.endsWith(".png"));
        assertNotEquals("pothole.png", savedName);
        assertTrue(Files.exists(tempDir.resolve(savedName)));

        service.deleteQuietly(savedName);
        assertFalse(Files.exists(tempDir.resolve(savedName)));
    }

    @Test
    void rejectsNonImageContentType() {
        FileStorageService service = new FileStorageService(tempDir.toString());
        MockMultipartFile textFile = new MockMultipartFile(
                "photo", "script.txt", "text/plain", "hello".getBytes()
        );

        assertThrows(IllegalArgumentException.class, () -> service.storeImage(textFile));
    }

    @Test
    void rejectsOversizedImage() {
        FileStorageService service = new FileStorageService(tempDir.toString());
        byte[] sixMb = new byte[6 * 1024 * 1024];
        MockMultipartFile largeFile = new MockMultipartFile(
                "photo", "big.jpg", "image/jpeg", sixMb
        );

        assertThrows(IllegalArgumentException.class, () -> service.storeImage(largeFile));
    }
}
