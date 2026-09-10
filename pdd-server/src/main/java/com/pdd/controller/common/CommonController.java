package com.pdd.controller.common;

import com.pdd.result.Result;
import com.pdd.result.ResultCode;
import com.pdd.utils.AliOssUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/common")
public class CommonController {

    @Autowired
    private AliOssUtil aliOssUtil;

    @PostMapping("/upload")
    public Result<String> upload(@RequestParam("file") MultipartFile file) {
        log.info("文件上传: {}", file.getOriginalFilename());

        try {
            String originalFilename = file.getOriginalFilename();
            if (originalFilename == null || originalFilename.isEmpty()) {
                return Result.error(ResultCode.BAD_REQUEST, "文件名为空");
            }

            int dotIndex = originalFilename.lastIndexOf(".");
            String extension = dotIndex >= 0 ? originalFilename.substring(dotIndex) : "";
            String objectName = UUID.randomUUID().toString() + extension;

            byte[] bytes = file.getBytes();
            String url = aliOssUtil.upload(bytes, objectName);

            log.info("文件上传成功: {}", url);
            return Result.ok(url);

        } catch (IOException e) {
            log.error("文件读取失败", e);
            return Result.error(ResultCode.INTERNAL_ERROR, "文件读取失败");
        } catch (RuntimeException e) {
            log.error("OSS 上传失败", e);
            return Result.error(ResultCode.INTERNAL_ERROR, "文件上传失败，请稍后重试");
        }
    }
}
