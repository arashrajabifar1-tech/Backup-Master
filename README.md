# Backup Master

**A lightweight, offline-first browser tool for creating and inspecting project backups.**  
**ابزار سبک و آفلاین برای تهیه و بررسی نسخهٔ پشتیبان پروژه‌ها و فایل‌ها**

## Overview

Backup Master is a single-file HTML application. It runs in a modern browser and processes selected files locally; it does not upload their contents to a server.

## Current capabilities

- Select a project folder (where supported by the browser) or multiple individual files.
- Select APK, OBB, ZIP, database and other files that you have already exported from your device or apps.
- Preserve relative folder paths when creating a ZIP archive.
- Review the contents of a selected ZIP archive.
- Show selected file count and total size before creating the backup.
- Use a compact Persian right-to-left interface.
- Run without a backend, CDN, npm install or external JavaScript library.

## Important limitations

- A browser page cannot automatically enumerate installed Android apps or access their private app data. Export files from the relevant app or use an Android backup utility first, then select those files here.
- ZIP inspection displays the archive contents; it is not a full restore or extraction workflow. Use a trusted file manager or ZIP utility to extract the archive.
- Very large backups may exceed available browser memory. Split large projects into smaller archives.
- Browser support for folder selection and file saving varies by device and browser.

## Run

1. Open [index.html](index.html) in a modern browser.
2. Select a project folder or the files you want to back up.
3. Review the file list and total size.
4. Choose **ساخت ZIP و ذخیره در گوشی** to create the archive.
5. Check the browser's download location.

For best compatibility with mobile browsers, open the file from a local web server or HTTPS when needed.

## Manual verification checklist

- [ ] Select several files and confirm the displayed count and total size.
- [ ] Select a folder and verify that relative paths are retained in the archive.
- [ ] Create a ZIP and open it with a trusted archive utility.
- [ ] Select a ZIP in the inspection tab and verify that its file list is displayed.
- [ ] Try duplicate file names and nested folders.
- [ ] Test on the target Android browser with a small project before using large backups.

No automated CI workflow or physical-device test result is claimed by this README.

## Privacy and safety

Selected files are processed in the browser. Do not select files you do not intend to include in a backup, and verify the resulting archive before deleting or moving any original data. Keep an independent copy of important backups.

## License

No license file is currently declared in this repository. Public visibility alone does not grant permission to reuse or redistribute this project. A license can be added after the project owner confirms the intended terms and asset rights.
