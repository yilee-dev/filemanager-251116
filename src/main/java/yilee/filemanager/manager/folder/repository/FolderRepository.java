package yilee.filemanager.manager.folder.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import yilee.filemanager.manager.folder.domain.entity.FolderObject;

import java.util.Optional;

public interface FolderRepository extends JpaRepository<FolderObject, Long>, FolderQueryRepository {
    Optional<FolderObject> findByParentIsNull();
}
