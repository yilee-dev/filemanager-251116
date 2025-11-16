package yilee.filemanager.manager.file.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import yilee.filemanager.manager.file.domain.entity.FileArtifact;

public interface FileArtifactRepository extends JpaRepository<FileArtifact, Long> {
}
