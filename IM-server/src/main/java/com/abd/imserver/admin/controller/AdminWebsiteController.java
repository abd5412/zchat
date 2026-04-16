package com.abd.imserver.admin.controller;

import com.abd.imserver.admin.context.AdminContext;
import com.abd.imserver.admin.service.WebsitePackageService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/website")
public class AdminWebsiteController {

    private final WebsitePackageService websitePackageService;

    public AdminWebsiteController(WebsitePackageService websitePackageService) {
        this.websitePackageService = websitePackageService;
    }

    @GetMapping("/latest")
    public Map<String, Object> latest(@RequestParam("platform") String platform) {
        Map<String, Object> body = new HashMap<String, Object>();
        body.put("item", websitePackageService.latestPackage(platform));
        return body;
    }

    @GetMapping("/packages")
    public Map<String, Object> packages(
            @RequestParam(value = "platform", required = false) String platform,
            @RequestParam(value = "limit", required = false, defaultValue = "20") int limit
    ) {
        List<Map<String, Object>> items = websitePackageService.listPackages(platform, limit);
        Map<String, Object> body = new HashMap<String, Object>();
        body.put("items", items);
        return body;
    }

    @PostMapping("/packages/upload")
    public Map<String, Object> upload(
            @RequestParam("platform") String platform,
            @RequestParam("version") String version,
            @RequestParam(value = "buildNumber", required = false) String buildNumber,
            @RequestParam(value = "changelog", required = false) String changelog,
            @RequestParam("file") MultipartFile file
    ) {
        Map<String, Object> item = websitePackageService.publishPackage(
                platform,
                version,
                buildNumber,
                changelog,
                file,
                AdminContext.get() == null ? null : AdminContext.get().getUserId()
        );
        Map<String, Object> body = new HashMap<String, Object>();
        body.put("item", item);
        return body;
    }
}
