CREATE TABLE storage
(
    id           BIGSERIAL PRIMARY KEY,
    storage_type VARCHAR(255),
    bucket       VARCHAR(255),
    path         VARCHAR(255),
    CONSTRAINT uq_storages_bucket_path UNIQUE (bucket, path)
);

INSERT INTO storage (storage_type, bucket, path)
VALUES ('STAGING', 'staging-bucket', 'files'),
       ('PERMANENT', 'permanent-bucket', 'files') ON CONFLICT (bucket, path) DO NOTHING;
