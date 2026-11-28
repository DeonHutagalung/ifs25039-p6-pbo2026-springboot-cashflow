package org.delcom.ifs25039springbootcashflow.adapter.storage;

import org.delcom.ifs25039springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25039springbootcashflow.domain.exception.ValidationException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/** Menyimpan upload (foto profil / bukti transaksi) ke UPLOAD_DIR dengan nama UUID + ekstensi. */
public class FileStorage {

    public static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED = Set.of("png", "jpg", "jpeg", "gif", "webp");

    private final Path root;

    public FileStorage(String uploadDir) {
        this.root = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new IllegalStateException("Tidak dapat membuat folder upload: " + root, e);
        }
    }

    public Path getRoot() {
        return root;
    }

    /** URL publik file yang dilayani Spring MVC di /uploads/**. */
    public static String urlOf(String fileName) {
        return "/uploads/" + fileName;
    }

    /** @return nama file relatif (UUID.ext) */
    public String store(String originalName, byte[] data) throws DomainException {
        if (data == null || data.length == 0) {
            throw new ValidationException("File kosong");
        }
        if (data.length > MAX_BYTES) {
            throw new ValidationException("Ukuran file maksimal 5 MB");
        }
        String extension = extensionOf(originalName);
        if (!ALLOWED.contains(extension)) {
            throw new ValidationException("Format file harus png, jpg, jpeg, gif, atau webp");
        }
        String fileName = UUID.randomUUID() + "." + extension;
        try {
            Files.write(root.resolve(fileName), data);
        } catch (IOException e) {
            throw new DomainException("Gagal menyimpan file: " + e.getMessage(), e);
        }
        return fileName;
    }

    /** Menghapus file bila ada; aman terhadap path traversal. */
    public void delete(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return;
        }
        Path target = root.resolve(fileName).normalize();
        if (!target.startsWith(root)) {
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
            // file yatim tidak fatal
        }
    }

    private static String extensionOf(String name) {
        if (name == null) {
            return "";
        }
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
