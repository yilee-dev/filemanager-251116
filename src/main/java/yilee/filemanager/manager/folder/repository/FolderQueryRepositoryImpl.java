package yilee.filemanager.manager.folder.repository;

import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import jakarta.persistence.EntityManager;
import yilee.filemanager.manager.folder.domain.dto.CursorResult;
import yilee.filemanager.manager.folder.domain.dto.FolderDto;
import yilee.filemanager.manager.folder.domain.entity.QFolderMetrics;
import yilee.filemanager.manager.folder.domain.entity.QFolderObject;
import yilee.filemanager.manager.folder.domain.enums.FolderScope;

import java.util.List;

public class FolderQueryRepositoryImpl implements FolderQueryRepository {
    private final JPAQueryFactory queryFactory;

    public FolderQueryRepositoryImpl(EntityManager em) {
        this.queryFactory = new JPAQueryFactory(em);
    }
    @Override
    public CursorResult<FolderDto> findChild(Long parentId, boolean privileged, Long nextCursor, int size) {
        QFolderObject folder = QFolderObject.folderObject;
        QFolderMetrics fm = QFolderMetrics.folderMetrics;

        BooleanBuilder condition = new BooleanBuilder()
                .and(folder.isDeleted.isFalse());

        if (parentId == null) {
            condition.and(folder.parent.isNull());
        } else {
            condition.and(folder.parent.id.eq(parentId));
        }

        if (nextCursor != null) {
            condition.and(folder.id.lt(nextCursor));
        }

        if (!privileged) {
            condition.and(folder.scope.eq(FolderScope.SHARED));
        }

        List<FolderDto> items = queryFactory
                .select(Projections.constructor(
                        FolderDto.class,
                        folder.id,
                        folder.parent.id,
                        folder.ownerId,
                        folder.name,
                        folder.scope,
                        folder.createdAt,
                        folder.updatedAt,
                        folder.isDeleted,
                        fm.directFileCount.coalesce(0L),
                        fm.directFolderCount.coalesce(0L)
                ))
                .from(folder)
                .leftJoin(fm).on(fm.folderId.eq(folder.id))
                .where(condition)
                .orderBy(folder.id.desc())
                .limit(size + 1)
                .fetch();

        boolean hasNext = items.size() > size;
        if (hasNext) items = items.subList(0, size);
        Long next = items.isEmpty() ? null : items.get(items.size() - 1).id();

        return new CursorResult<>(items, next, hasNext);
    }
}
