package com.example.website_maytinh.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final String URL_PREFIX = "/uploads/products/";
    private static final Set<String> ALLOWED = Set.of("jpg", "jpeg", "png", "webp", "gif");

    private final Path productDir;

    public FileStorageService(@Value("${app.upload-dir:uploads}") String uploadDir) {
        this.productDir = Path.of(uploadDir).toAbsolutePath().resolve("products");
    }

    /** Lưu ảnh và trả về đường dẫn web (/uploads/products/xxx.jpg). */
    public String saveProductImage(MultipartFile file) {
        if (file.getSize() > 5L * 1024 * 1024) {
            throw new IllegalArgumentException("Ảnh vượt quá 5 MB. Vui lòng chọn ảnh nhỏ hơn.");
        }
        String original = StringUtils.cleanPath(file.getOriginalFilename() == null ? "" : file.getOriginalFilename());
        String ext = StringUtils.getFilenameExtension(original);
        if (ext == null || !ALLOWED.contains(ext.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Chỉ chấp nhận ảnh jpg, jpeg, png, webp, gif");
        }
        String name = UUID.randomUUID() + "." + ext.toLowerCase(Locale.ROOT);
        try {
            Files.createDirectories(productDir);
            file.transferTo(productDir.resolve(name));
        } catch (IOException e) {
            throw new UncheckedIOException("Không lưu được ảnh", e);
        }
        return URL_PREFIX + name;
    }

    public void deleteQuietly(String webPath) {
        if (webPath == null || !webPath.startsWith(URL_PREFIX)) return;
        try {
            Files.deleteIfExists(productDir.resolve(webPath.substring(URL_PREFIX.length())));
        } catch (IOException ignored) {
            // không quan trọng nếu xóa ảnh cũ thất bại
        }
    }
}
