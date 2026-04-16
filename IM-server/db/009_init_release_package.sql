CREATE TABLE IF NOT EXISTS im_release_package (
    id BIGSERIAL PRIMARY KEY,
    platform VARCHAR(30) NOT NULL,
    version VARCHAR(50) NOT NULL,
    build_number VARCHAR(50) NOT NULL DEFAULT '',
    changelog TEXT NOT NULL DEFAULT '',
    file_name VARCHAR(255) NOT NULL,
    stored_file_name VARCHAR(255) NOT NULL UNIQUE,
    file_size BIGINT NOT NULL,
    content_type VARCHAR(120) NOT NULL DEFAULT '',
    download_path VARCHAR(500) NOT NULL,
    is_latest BOOLEAN NOT NULL DEFAULT TRUE,
    created_by BIGINT,
    published_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_release_package_creator FOREIGN KEY (created_by) REFERENCES im_user(id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_release_package_platform_latest ON im_release_package(platform, is_latest, published_at DESC);
CREATE INDEX IF NOT EXISTS idx_release_package_platform_published ON im_release_package(platform, published_at DESC);

COMMENT ON TABLE im_release_package IS '官网安装包发布记录';
COMMENT ON COLUMN im_release_package.platform IS '平台: macos/windows/ios/android';
COMMENT ON COLUMN im_release_package.version IS '版本号';
COMMENT ON COLUMN im_release_package.build_number IS '构建号';
COMMENT ON COLUMN im_release_package.changelog IS '更新说明';
COMMENT ON COLUMN im_release_package.download_path IS '下载接口路径';
COMMENT ON COLUMN im_release_package.is_latest IS '是否为该平台最新版本';
