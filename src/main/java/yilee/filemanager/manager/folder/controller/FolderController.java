package yilee.filemanager.manager.folder.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import yilee.filemanager.manager.folder.domain.dto.CreateFolderRequest;
import yilee.filemanager.manager.folder.domain.dto.CursorPageResponse;
import yilee.filemanager.manager.folder.domain.dto.FolderDto;
import yilee.filemanager.manager.folder.domain.dto.UpdateFolderRequest;
import yilee.filemanager.manager.folder.service.FolderService;
import yilee.filemanager.member.domain.dto.MemberDto;
import yilee.filemanager.member.domain.entity.Member;
import yilee.filemanager.member.repository.MemberRepository;

import java.util.NoSuchElementException;

@Slf4j
@RestController
@RequestMapping("/api/v1/folders")
@RequiredArgsConstructor
public class FolderController {
    private final FolderService folderService;
    private final MemberRepository memberRepository;

    private Member resolveMember(MemberDto principal) {
        if (principal == null) return null;
        return memberRepository.findById(principal.id())
                .orElseThrow(() -> new NoSuchElementException("member not found: " + principal.id()));
    }

    // POST /api/v1/folders  (폴더 생성)
    @PostMapping
    public FolderDto createFolder(
            @Valid @RequestBody CreateFolderRequest request,
            @AuthenticationPrincipal(errorOnInvalidType = false) MemberDto principal
    ) {
        Long creatorId = (principal != null) ? principal.id() : null;
        return folderService.createFolder(request, creatorId);
    }

    // GET /api/v1/folders/root  (ROOT 폴더 단건 조회)
    @GetMapping("/root")
    public FolderDto getRootFolder(
            @AuthenticationPrincipal(errorOnInvalidType = false) MemberDto principal
    ) {
        Member viewer = resolveMemberOrNull(principal);
        return folderService.getRootFolderDto(viewer);
    }

    private Member resolveMemberOrNull(MemberDto principal) {
        if (principal == null) return null;
        return memberRepository.findById(principal.id())
                .orElseThrow(() -> new NoSuchElementException("member not found: " + principal.id()));
    }

    // GET /api/v1/folders/{id}  (단건 조회)
    @GetMapping("/{folderId}")
    public FolderDto getFolder(
            @PathVariable Long folderId,
            @AuthenticationPrincipal(errorOnInvalidType = false) MemberDto principal
    ) {
        Member viewer = resolveMemberOrNull(principal);
        return folderService.getFolder(folderId, viewer);
    }

    // GET /api/v1/folders/{id}/children?cursor=&size=
    @GetMapping("/{folderId}/children")
    public CursorPageResponse<FolderDto> getChildren(
            @PathVariable Long folderId,
            @RequestParam(required = false) Long cursor,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal(errorOnInvalidType = false) MemberDto principal
    ) {
        Member viewer = resolveMemberOrNull(principal);
        return folderService.getChildren(folderId, viewer, cursor, size);
    }

    // DELETE /api/v1/folders/{id}
    @DeleteMapping("/{folderId}")
    public ResponseEntity<Void> deleteFolder(
            @PathVariable Long folderId,
            @AuthenticationPrincipal(errorOnInvalidType = false) MemberDto principal
    ) {
        Member actor = resolveMemberOrNull(principal);
        folderService.deleteFolder(folderId, actor);
        return ResponseEntity.noContent().build();
    }

    // PATCH /api/v1/folders/{id}
    @PatchMapping("/{folderId}")
    public FolderDto updateFolder(
            @PathVariable Long folderId,
            @RequestBody UpdateFolderRequest request,
            @AuthenticationPrincipal(errorOnInvalidType = false) MemberDto principal
    ) {
        Member actor = resolveMemberOrNull(principal);
        return folderService.updateFolder(folderId, request, actor);
    }

}
