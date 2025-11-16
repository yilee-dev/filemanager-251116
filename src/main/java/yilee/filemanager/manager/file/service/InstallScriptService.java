package yilee.filemanager.manager.file.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import yilee.filemanager.manager.file.domain.entity.FileArtifact;
import yilee.filemanager.manager.file.domain.entity.FileObject;
import yilee.filemanager.manager.file.domain.enums.FileType;

import java.util.List;

@Service
@RequiredArgsConstructor
public class InstallScriptService {
    @Value("${file.script.base-url}")
    private String baseUrl;

    public String buildBatchInstallScript(List<FileObject> files) {
        StringBuilder sb = new StringBuilder();

        // ===== 공통 헤더 =====
        sb.append("@echo off\r\n")
                .append("setlocal enabledelayedexpansion\r\n\r\n")
                .append("set BASE_URL=").append(baseUrl).append("\r\n")
                .append("set DOWNLOAD_DIR=%TEMP%\\ifm-downloads\r\n")
                .append("if not exist \"%DOWNLOAD_DIR%\" mkdir \"%DOWNLOAD_DIR%\"\r\n\r\n")
                .append("goto :main\r\n\r\n");

        // ===== 공통 함수: 프로세스 체크 =====
        sb.append(":check_process\r\n")
                .append("tasklist /FI \"IMAGENAME eq %~1\" | find /I \"%~1\" >NUL\r\n")
                .append("if %ERRORLEVEL%==0 (\r\n")
                .append("  echo [SKIP] %~1 프로세스가 실행중입니다.\r\n")
                .append("  exit /b 1\r\n")
                .append(")\r\n")
                .append("exit /b 0\r\n\r\n");

        // ===== 공통 함수: 한 개 설치 =====
        sb.append(":install_one\r\n")
                .append("set FILE_ID=%~1\r\n")
                .append("set PROC_NAME=%~2\r\n")
                .append("set INSTALL_PATH=%~3\r\n")
                .append("set DOWNLOAD_FILE_NAME=%~4\r\n")
                .append("set CMD_LINE=%~5\r\n")
                .append("echo.\r\n")
                .append("echo ==== [%FILE_ID%] Installing to %INSTALL_PATH% ====\r\n")
                .append("if not \"%PROC_NAME%\"==\"\" (\r\n")
                .append("  call :check_process \"%PROC_NAME%\"\r\n")
                .append("  if %ERRORLEVEL% NEQ 0 (\r\n")
                .append("    echo 프로세스 실행 중이므로 설치를 건너뜁니다.\r\n")
                .append("    exit /b 0\r\n")
                .append("  )\r\n")
                .append(")\r\n")
                .append("if exist \"%INSTALL_PATH%\" (\r\n")
                .append("  echo 이미 설치되어 있습니다. (%INSTALL_PATH%)\r\n")
                .append("  exit /b 0\r\n")
                .append(")\r\n")
                .append("set DOWNLOAD_URL=%BASE_URL%/files/%FILE_ID%/download\r\n")
                .append("set TMP_FILE=%DOWNLOAD_DIR%\\%DOWNLOAD_FILE_NAME%\r\n")
                .append("echo 다운로드 중: %DOWNLOAD_URL%\r\n")
                .append("powershell -Command \"Invoke-WebRequest -Uri '%DOWNLOAD_URL%' -OutFile '%TMP_FILE%'\"\r\n")
                .append("if not exist \"%TMP_FILE%\" (\r\n")
                .append("  echo [ERROR] 다운로드 실패\r\n")
                .append("  exit /b 1\r\n")
                .append(")\r\n")
                .append("echo 설치 실행: \"%TMP_FILE%\" %CMD_LINE%\r\n")
                .append("start \"\" \"%TMP_FILE%\" %CMD_LINE%\r\n")
                .append("exit /b 0\r\n\r\n");

        // ===== main: 각 파일에 대한 install_one 호출 =====
        sb.append(":main\r\n");

        for (FileObject f : files) {
            if (f.getFileType() != FileType.INSTALL) continue;
            FileArtifact a = f.getArtifact();
            if (a == null) continue;

            String proc = nvl(a.getProcessName());
            String installPath = nvl(a.getInstallPath());
            if (installPath.isBlank()) {
                // 기본값: Program Files 밑에 폴더명
                installPath = "C:\\\\Program Files\\\\" + stripExt(f.getOriginalFilename());
            }
            String downloadName = f.getStoreFilename(); // 실제 저장명 사용
            String cmdLine = nvl(a.getCommandLine());

            sb.append("call :install_one ")
                    .append(f.getId()).append(" ")
                    .append("\"").append(escape(proc)).append("\" ")
                    .append("\"").append(escape(installPath)).append("\" ")
                    .append("\"").append(escape(downloadName)).append("\" ")
                    .append("\"").append(escape(cmdLine)).append("\"\r\n");
        }

        sb.append("\r\necho.\r\n")
                .append("echo ==== 모든 설치 작업 완료 ====\r\n")
                .append("endlocal\r\n")
                .append("exit /b 0\r\n");

        return sb.toString();
    }

    private String nvl(String s) {
        return s == null ? "" : s;
    }

    private String escape(String s) {
        return s.replace("\"", "\"\"");
    }

    private String stripExt(String name) {
        if (name == null) return "";
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }
}
