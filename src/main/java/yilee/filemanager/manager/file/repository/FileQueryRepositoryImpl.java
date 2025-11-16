package yilee.filemanager.manager.file.repository;

import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.Expressions;
import com.querydsl.jpa.impl.JPAQueryFactory;
import jakarta.persistence.EntityManager;
import yilee.filemanager.manager.file.domain.dto.FileArtifactDto;
import yilee.filemanager.manager.file.domain.dto.FileDto;
import yilee.filemanager.manager.file.domain.entity.QFileObject;
import yilee.filemanager.manager.file.domain.enums.FileType;
import yilee.filemanager.manager.folder.domain.dto.CursorResult;

import java.util.List;

public class FileQueryRepositoryImpl implements FileQueryRepository {
    private final JPAQueryFactory queryFactory;

    public FileQueryRepositoryImpl(EntityManager em) {
        this.queryFactory = new JPAQueryFactory(em);
    }

    @Override
    public CursorResult<FileDto> findByFolder(Long folderId, FileType fileType, Long nextCursor, int size) {
        QFileObject file = QFileObject.fileObject;

        BooleanBuilder condition = new BooleanBuilder()
                .and(file.deleted.isFalse())
                .and(file.folder.id.eq(folderId));

        if (fileType != null) {
            condition.and(file.fileType.eq(fileType));
        }

        if (nextCursor != null) {
            condition.and(file.id.lt(nextCursor));
        }

        List<FileDto> list = queryFactory
                .select(Projections.constructor(
                        FileDto.class,
                        file.id,
                        file.folder.id,
                        file.ownerId,
                        file.originalFilename,
                        file.storeFilename,
                        file.contentType,
                        file.fileSize,
                        file.fileType,
                        file.version,
                        file.uploadedAt,
                        file.deleted,
                        // artifact는 여기선 null로 두고,
                        // 상세 조회 시 엔티티 → DTO 변환에서 채워도 됨.
                        Expressions.nullExpression(FileArtifactDto.class)
                ))
                .from(file)
                .where(condition)
                .orderBy(file.id.desc())
                .limit(size + 1)
                .fetch();

        boolean hasNext = list.size() > size;
        if (hasNext) list = list.subList(0, size);
        Long next = list.isEmpty() ? null : list.get(list.size() - 1).id();

        return new CursorResult<>(list, next, hasNext);
    }
}
