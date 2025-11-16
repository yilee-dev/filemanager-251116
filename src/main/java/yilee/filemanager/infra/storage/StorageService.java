package yilee.filemanager.infra.storage;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import yilee.filemanager.infra.storage.exception.CreateStorageException;
import yilee.filemanager.manager.file.domain.entity.FileObject;
import yilee.filemanager.manager.folder.domain.entity.FolderObject;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class StorageService {

    private final StorageProps storageProps;


    public Path getRootPath() {
        return storageProps.getRoot().toAbsolutePath().normalize();
    }

    public Path resolveFilePath(FileObject file) {
        Path path = getRootPath().resolve(file.getStoragePath()).normalize();
        ensureUnderRoot(path);
        return path;
    }

    public List<String> getBreadcrumbsForUi(FolderObject folder) {
        List<String> pathNames = new ArrayList<>();

        for (FolderObject current = folder; current != null; current = current.getParent()) {
            String name = current.getName();
            pathNames.add(name);
        }

        Collections.reverse(pathNames);
        return pathNames;
    }

    // ========= 물리 경로(디스크) ==========

    /**
     * 폴더 ID 기반 경로 segment 생성
     * 예: ROOT(id=1) → child(id=5) → child(id=23) 이면
     * [ "1", "5", "23" ] 리턴
     */
    private List<String> getIdSegments(FolderObject folder) {
        List<String> segments = new ArrayList<>();

        for (FolderObject current = folder; current != null; current = current.getParent()) {
            if (current.getId() == null) {
                throw new IllegalStateException("Folder must be persisted before using storage: " + current);
            }
            segments.add(String.valueOf(current.getId()));
        }

        Collections.reverse(segments);
        return segments;
    }

    /**
     * ID 기반으로 물리 디렉터리 전체 경로 계산
     * 예: rootDir/1/5/23
     */
    public Path resolveFolderPath(FolderObject folder) {
        Path path = getRootPath();

        for (String seg : getIdSegments(folder)) {
            path = path.resolve(seg);
        }

        path = path.normalize();
        ensureUnderRoot(path);
        return path;
    }

    /**
     * root 기준 상대 경로로 변환
     * 예: C:/file-manager/1/5/file.txt → "1/5/file.txt"
     */
    public String toRelative(Path absolute) {
        return getRootPath().relativize(absolute.normalize()).toString();
    }

    // ========= 폴더/파일 실제 생성/저장 ==========

    public void createFolder(FolderObject folder) {
        if (folder == null) return;

        Path dir = resolveFolderPath(folder);
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new CreateStorageException("Folder create exception: " + dir, e);
        }
    }

    public String generateStoreName(String originalFilename) {
        String ext = extractExt(originalFilename);
        String base = UUID.randomUUID().toString();
        return (ext != null && !ext.isBlank()) ? base + "." + ext : base;
    }

    public StoredFile saveFileUnderFolder(FolderObject folder, InputStream in, String storeFilename) {
        createFolder(folder); // 폴더 없으면 생성
        Path folderPath = resolveFolderPath(folder);

        validateFileName(storeFilename);

        Path target = folderPath.resolve(storeFilename).normalize();
        ensureUnderRoot(target);

        long size;
        String sha256;
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");

            try (DigestInputStream din = new DigestInputStream(in, md);
                 OutputStream out = Files.newOutputStream(
                         target,
                         StandardOpenOption.CREATE,
                         StandardOpenOption.TRUNCATE_EXISTING
                 )) {
                size = copy(din, out);
            }

            sha256 = hex(md.digest());
        } catch (Exception e) {
            throw new CreateStorageException("File save exception", e);
        }

        return new StoredFile(target, toRelative(target), size, sha256);
    }


    private static long copy(InputStream in, OutputStream out) throws IOException {
        byte[] buf = new byte[8192];
        long total = 0;
        int r;
        while ((r = in.read(buf)) != -1) {
            out.write(buf, 0, r);
            total += r;
        }
        return total;
    }

    private static String extractExt(String name) {
        int p = (name == null) ? -1 : name.lastIndexOf('.');
        return (p > -1) ? name.substring(p + 1) : null;
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private void validateFileName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("File name is empty");
        }
        if (name.contains("/") || name.contains("\\") || name.contains("..")) {
            throw new IllegalArgumentException("Invalid file name: " + name);
        }
    }

    private void ensureUnderRoot(Path path) {
        Path root = getRootPath();
        if (!path.startsWith(root)) {
            throw new SecurityException("Path traversal detected: " + path);
        }
    }

    public record StoredFile(Path absolutePath, String relativePath, long size, String sha256) {}
}
