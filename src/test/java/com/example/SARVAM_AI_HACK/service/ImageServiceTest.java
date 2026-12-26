package com.example.SARVAM_AI_HACK.service;

import com.example.SARVAM_AI_HACK.exception.BadRequestException;
import com.example.SARVAM_AI_HACK.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ImageServiceTest {

    @TempDir
    Path tempDir;

    private static final byte[] VALID_PNG = new byte[]{
            (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D
    };

    private static final byte[] VALID_JPEG = new byte[]{
            (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0,
            0x00, 0x10, 'J', 'F', 'I', 'F', 0x00, 0x01
    };

    @Test
    void storeLoadAndDeleteValidPngAndJpeg() {
        ImageService service = new ImageService(tempDir.toString());

        MockMultipartFile png = new MockMultipartFile("file", "photo.png", "image/png", VALID_PNG);
        ImageService.StoredImage storedPng = service.storeListingImage(png);
        assertEquals("image/png", storedPng.contentType());
        assertTrue(storedPng.imageKey().startsWith("listings/"));

        ImageService.LoadedImage loaded = service.loadImage(storedPng.imageKey());
        assertEquals("image/png", loaded.contentType());
        assertArrayEquals(VALID_PNG, loaded.bytes());

        service.deleteQuietly(storedPng.imageKey());
        assertThrows(ResourceNotFoundException.class, () -> service.loadImage(storedPng.imageKey()));

        MockMultipartFile jpg = new MockMultipartFile("file", "photo.jpg", "image/jpeg", VALID_JPEG);
        ImageService.StoredImage storedJpg = service.storeListingImage(jpg);
        assertEquals("image/jpeg", storedJpg.contentType());
    }

    @Test
    void rejectsEmptyUnsupportedSpoofedAndOversizedFiles() {
        ImageService service = new ImageService(tempDir.toString());

        MockMultipartFile empty = new MockMultipartFile("file", "empty.png", "image/png", new byte[0]);
        assertThrows(BadRequestException.class, () -> service.storeListingImage(empty));

        MockMultipartFile pdf = new MockMultipartFile("file", "doc.pdf", "application/pdf", VALID_PNG);
        assertThrows(BadRequestException.class, () -> service.storeListingImage(pdf));

        MockMultipartFile spoofed = new MockMultipartFile("file", "fake.png", "image/png", "not-an-image".getBytes());
        assertThrows(BadRequestException.class, () -> service.storeListingImage(spoofed));

        byte[] oversized = new byte[(int) ImageService.MAX_IMAGE_BYTES + 1];
        System.arraycopy(VALID_PNG, 0, oversized, 0, VALID_PNG.length);
        MockMultipartFile big = new MockMultipartFile("file", "big.png", "image/png", oversized);
        assertThrows(BadRequestException.class, () -> service.storeListingImage(big));
    }

    @Test
    void rejectsPathTraversalKey() {
        ImageService service = new ImageService(tempDir.toString());
        assertThrows(BadRequestException.class, () -> service.loadImage("../secret.txt"));
    }
}
