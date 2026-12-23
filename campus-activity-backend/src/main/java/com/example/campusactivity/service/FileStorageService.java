package com.example.campusactivity.service;

import com.example.campusactivity.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif");
    private static final long COVER_MAX_BYTES = 5L * 1024 * 1024;
    private static final long AVATAR_MAX_BYTES = 2L * 1024 * 1024;

    private final Path uploadRoot;

    public FileStorageService(@Value("${app.upload-dir}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public String storeCover(MultipartFile file) {
        return store(file, "covers", COVER_MAX_BYTES);
    }

    public String storeAvatar(MultipartFile file) {
        return store(file, "avatars", AVATAR_MAX_BYTES);
    }

    private String store(MultipartFile file, String folder, long maxBytes) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "请选择要上传的图片");
        }
        if (file.getSize() > maxBytes) {
            throw new BusinessException(400, maxBytes == COVER_MAX_BYTES ? "封面图片不能超过 5MB" : "头像图片不能超过 2MB");
        }
        String original = StringUtils.cleanPath(file.getOriginalFilename() == null ? "" : file.getOriginalFilename());
        int dot = original.lastIndexOf('.');
        String extension = dot < 0 ? "" : original.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException(400, "仅支持 jpg、jpeg、png、gif 图片");
        }
        try {
            byte[] bytes = file.getBytes();
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null) {
                throw new BusinessException(400, "上传的文件不是有效图片");
            }
            Path directory = uploadRoot.resolve(folder).normalize();
            Files.createDirectories(directory);
            String filename = UUID.randomUUID().toString().replace("-", "") + "." + extension;
            Path target = directory.resolve(filename).normalize();
            if (!target.startsWith(directory)) {
                throw new BusinessException(400, "文件保存路径不合法");
            }
            Files.write(target, bytes);
            return "/uploads/" + folder + "/" + filename;
        } catch (IOException ex) {
            throw new BusinessException(500, "文件保存失败，请稍后重试");
        }
    }
}
