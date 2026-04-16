package com.abd.imserver.admin.controller;

import com.abd.imserver.admin.service.WebsitePackageService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

@RestController
public class WebsitePublicController {

    private final WebsitePackageService websitePackageService;

    public WebsitePublicController(WebsitePackageService websitePackageService) {
        this.websitePackageService = websitePackageService;
    }

    @GetMapping("/public/website/latest")
    public Map<String, Object> latest(@RequestParam("platform") String platform) {
        Map<String, Object> body = new HashMap<String, Object>();
        body.put("item", websitePackageService.latestPackage(platform));
        return body;
    }

    @GetMapping("/public/releases/files")
    public ResponseEntity<Resource> download(@RequestParam("key") String key) {
        Resource resource = websitePackageService.loadPackageFile(key);
        String contentType = websitePackageService.contentType(key);
        String fileName = websitePackageService.originalFileName(key);

        String encodedName = UriUtils.encode(fileName, StandardCharsets.UTF_8);
        String contentDisposition = "attachment; filename*=UTF-8''" + encodedName;

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType == null || contentType.isEmpty() ? "application/octet-stream" : contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition)
                .body(resource);
    }

    @GetMapping("/public/releases/files/{storedFileName}")
    public ResponseEntity<Resource> downloadLegacy(@PathVariable("storedFileName") String storedFileName) {
        return download(storedFileName);
    }
}
