package yilee.filemanager.manager.file.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import yilee.filemanager.manager.file.domain.entity.FileObject;

public interface FileRepository extends JpaRepository<FileObject, Long>, FileQueryRepository {
    @Query("select max(f.version) from FileObject f " +
               "where f.folder.id = :folderId and f.originalFilename = :filename")
        Integer findMaxVersion(@Param("folderId") Long folderId,
                               @Param("filename") String filename);

}
