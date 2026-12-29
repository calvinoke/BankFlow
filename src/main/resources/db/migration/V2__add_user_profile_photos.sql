ALTER TABLE users
    ADD COLUMN profile_photo_key VARCHAR(500),
    ADD COLUMN profile_photo_content_type VARCHAR(100),
    ADD COLUMN profile_photo_size BIGINT,
    ADD COLUMN profile_photo_updated_at TIMESTAMPTZ;

ALTER TABLE users
    ADD CONSTRAINT chk_users_profile_photo_size
    CHECK (
        profile_photo_size IS NULL
        OR profile_photo_size BETWEEN 1 AND 5242880
    );

ALTER TABLE users
    ADD CONSTRAINT chk_users_profile_photo_type
    CHECK (
        profile_photo_content_type IS NULL
        OR profile_photo_content_type IN (
            'image/jpeg',
            'image/png',
            'image/webp'
        )
    );

ALTER TABLE users
    ADD CONSTRAINT chk_users_profile_photo_metadata
    CHECK (
        (
            profile_photo_key IS NULL
            AND profile_photo_content_type IS NULL
            AND profile_photo_size IS NULL
            AND profile_photo_updated_at IS NULL
        )
        OR
        (
            profile_photo_key IS NOT NULL
            AND profile_photo_content_type IS NOT NULL
            AND profile_photo_size IS NOT NULL
            AND profile_photo_updated_at IS NOT NULL
        )
    );