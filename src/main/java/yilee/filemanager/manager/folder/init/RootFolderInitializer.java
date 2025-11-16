package yilee.filemanager.manager.folder.init;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import yilee.filemanager.manager.folder.domain.entity.FolderObject;
import yilee.filemanager.manager.folder.domain.enums.FolderScope;
import yilee.filemanager.manager.folder.repository.FolderRepository;

@Component
@RequiredArgsConstructor
public class RootFolderInitializer {
    private final FolderRepository folderRepository;

    @PostConstruct
    public void ensureRootFolder() {
        folderRepository.findByParentIsNull()
                .orElseGet(() -> {
                    FolderObject root = FolderObject.builder()
                            .name("ROOT")
                            .parent(null)
                            .scope(FolderScope.SHARED)
                            .ownerId(1L)
                            .build();
                    return folderRepository.save(root);
                });
    }
}
