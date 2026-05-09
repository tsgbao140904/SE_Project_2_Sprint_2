-- =====================================================
-- UNIFIED SCHEMA: Recipe Discovery
-- Single file – run once on empty database.
-- Contains: base schema + 5 feature modules + seed data
-- =====================================================

CREATE DATABASE IF NOT EXISTS recipe_discovery
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
USE recipe_discovery;

-- =====================================================
-- 1. USERS
-- =====================================================
CREATE TABLE IF NOT EXISTS users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  full_name VARCHAR(100) NOT NULL,
  email VARCHAR(100) NOT NULL UNIQUE,
  password VARCHAR(255) NOT NULL,
  role VARCHAR(20) NOT NULL DEFAULT 'USER',
  avatar_url VARCHAR(500) DEFAULT 'https://ui-avatars.com/api/?name=User&background=4caf50&color=fff',
  note VARCHAR(255) NULL,
  status VARCHAR(20) DEFAULT 'ACTIVE',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 2. CATEGORIES (hệ thống)
-- =====================================================
CREATE TABLE IF NOT EXISTS categories (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(50) NOT NULL UNIQUE,
  color_code VARCHAR(50) NOT NULL DEFAULT '#4caf50',
  icon VARCHAR(50) DEFAULT 'utensils',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 3. USER CUSTOM CATEGORIES
-- =====================================================
CREATE TABLE IF NOT EXISTS user_categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    color_code VARCHAR(20),
    icon VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_user_category_user
        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 4. RECIPES (đã bao gồm nutrition fields)
-- =====================================================
CREATE TABLE IF NOT EXISTS recipes (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  user_category_id BIGINT NULL,
  category_id BIGINT NULL,
  title VARCHAR(150) NOT NULL,
  ingredients TEXT NOT NULL,
  instructions TEXT NOT NULL,
  calories INT DEFAULT 0,
  protein DECIMAL(8,2) NULL,
  carb DECIMAL(8,2) NULL,
  fat DECIMAL(8,2) NULL,
  cooking_time INT DEFAULT 0,
  servings INT DEFAULT 1,
  image_url TEXT,
  is_public TINYINT(1) NOT NULL DEFAULT 0,

  status VARCHAR(20) DEFAULT NULL,
  rejected_reason TEXT,

  share_status VARCHAR(20) NULL,
  share_approved_at DATETIME NULL,
  share_rejected_reason TEXT NULL,

  version INT NOT NULL DEFAULT 0,

  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

  CONSTRAINT fk_recipes_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_recipes_category FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE SET NULL,
  CONSTRAINT fk_recipes_user_category FOREIGN KEY (user_category_id) REFERENCES user_categories(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 5. KITCHEN CIRCLE PRIVATE SHARING
-- =====================================================
CREATE TABLE IF NOT EXISTS kitchen_circles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    description TEXT NULL,
    invite_token VARCHAR(64) NULL,
    banner_image_url VARCHAR(500) NULL,
    accent_color VARCHAR(20) DEFAULT '#0f766e',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_kc_invite_token (invite_token),
    INDEX idx_kc_owner (owner_id),
    CONSTRAINT fk_kc_owner FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS kitchen_circle_members (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    circle_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'MEMBER',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    invitation_type VARCHAR(20) NULL,
    invited_by BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    responded_at TIMESTAMP NULL,
    UNIQUE KEY uk_circle_member (circle_id, user_id),
    INDEX idx_kcm_user (user_id),
    INDEX idx_kcm_circle_status (circle_id, status),
    CONSTRAINT fk_kcm_circle FOREIGN KEY (circle_id) REFERENCES kitchen_circles(id) ON DELETE CASCADE,
    CONSTRAINT fk_kcm_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_kcm_invited_by FOREIGN KEY (invited_by) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS recipe_shares (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    recipe_id BIGINT NOT NULL,
    owner_id BIGINT NOT NULL,
    target_user_id BIGINT NULL,
    circle_id BIGINT NULL,
    share_type VARCHAR(20) NOT NULL,
    message TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_recipe_share_user (recipe_id, target_user_id),
    UNIQUE KEY uk_recipe_share_circle (recipe_id, circle_id),
    INDEX idx_rs_target_user (target_user_id),
    INDEX idx_rs_circle (circle_id),
    CONSTRAINT fk_rs_recipe FOREIGN KEY (recipe_id) REFERENCES recipes(id) ON DELETE CASCADE,
    CONSTRAINT fk_rs_owner FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_rs_target_user FOREIGN KEY (target_user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_rs_circle FOREIGN KEY (circle_id) REFERENCES kitchen_circles(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 6. FAVORITES
-- =====================================================
CREATE TABLE IF NOT EXISTS favorites (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  recipe_id BIGINT NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY unique_fav (user_id, recipe_id),
  CONSTRAINT fk_fav_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_fav_recipe FOREIGN KEY (recipe_id) REFERENCES recipes(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 6. MEAL PLANS
-- =====================================================
CREATE TABLE IF NOT EXISTS meal_plans (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    week_start_date DATE NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY unique_user_week (user_id, week_start_date),
    CONSTRAINT fk_meal_plan_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 7. MEAL PLAN ITEMS (đã bao gồm nutrition snapshot)
-- =====================================================
CREATE TABLE IF NOT EXISTS meal_plan_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    meal_plan_id BIGINT NOT NULL,
    day_of_week INT NOT NULL,
    meal_type VARCHAR(20) NOT NULL,
    recipe_id BIGINT NULL,
    quantity INT NOT NULL DEFAULT 1,
    snapshot_calories INT NULL,
    snapshot_protein DECIMAL(8,2) NULL,
    snapshot_carb DECIMAL(8,2) NULL,
    snapshot_fat DECIMAL(8,2) NULL,
    snapshot_servings INT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_item_plan FOREIGN KEY (meal_plan_id) REFERENCES meal_plans(id) ON DELETE CASCADE,
    CONSTRAINT fk_item_recipe FOREIGN KEY (recipe_id) REFERENCES recipes(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 8. RECIPE REVIEWS
-- =====================================================
CREATE TABLE IF NOT EXISTS recipe_reviews (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    recipe_id        BIGINT NOT NULL,
    user_id          BIGINT NOT NULL,
    rating           TINYINT NOT NULL DEFAULT 5 COMMENT '1-5 sao; 0 = reply',
    comment          TEXT,
    parent_id        BIGINT NULL COMMENT 'NULL = review gốc',
    mention_user_id  BIGINT NULL COMMENT 'User được @mention khi reply',
    created_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP NULL ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_review_recipe   FOREIGN KEY (recipe_id)       REFERENCES recipes(id)        ON DELETE CASCADE,
    CONSTRAINT fk_review_user     FOREIGN KEY (user_id)         REFERENCES users(id)          ON DELETE CASCADE,
    CONSTRAINT fk_review_parent   FOREIGN KEY (parent_id)       REFERENCES recipe_reviews(id) ON DELETE CASCADE,
    CONSTRAINT fk_review_mention  FOREIGN KEY (mention_user_id) REFERENCES users(id)          ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 9. REPORTS
-- =====================================================
CREATE TABLE IF NOT EXISTS reports (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    reporter_id     BIGINT NOT NULL,
    target_type     VARCHAR(20) NOT NULL,
    target_id       BIGINT NOT NULL,
    reason          VARCHAR(100) NOT NULL,
    description     TEXT,
    status          VARCHAR(20) DEFAULT 'PENDING',
    admin_note      TEXT,
    processed_by    BIGINT NULL,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    processed_at    TIMESTAMP NULL,
    CONSTRAINT fk_report_reporter  FOREIGN KEY (reporter_id)  REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_report_processor FOREIGN KEY (processed_by) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 10. TAGS
-- =====================================================
CREATE TABLE IF NOT EXISTS tags (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(100)  NOT NULL,
    slug       VARCHAR(100)  NOT NULL,
    color_code VARCHAR(20)   DEFAULT '#667eea',
    is_active  TINYINT(1)    NOT NULL DEFAULT 1,
    created_at TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_tag_name (name),
    UNIQUE KEY uk_tag_slug (slug),
    INDEX idx_tag_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS recipe_tags (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    recipe_id  BIGINT    NOT NULL,
    tag_id     BIGINT    NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_recipe_tag (recipe_id, tag_id),
    INDEX idx_rt_tag (tag_id),
    CONSTRAINT fk_rt_recipe FOREIGN KEY (recipe_id) REFERENCES recipes(id) ON DELETE CASCADE,
    CONSTRAINT fk_rt_tag    FOREIGN KEY (tag_id)     REFERENCES tags(id)    ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 11. NOTIFICATIONS
-- =====================================================
CREATE TABLE IF NOT EXISTS notifications (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id        BIGINT       NOT NULL,
    type           VARCHAR(50)  NOT NULL COMMENT 'RECIPE_SHARED, ACCOUNT_BLOCKED, MEAL_REMINDER',
    title          VARCHAR(255) NOT NULL,
    message        TEXT         NULL,
    reference_type VARCHAR(50)  NULL,
    reference_id   BIGINT       NULL,
    is_read        TINYINT(1)   NOT NULL DEFAULT 0,
    dedupe_key     VARCHAR(255) NULL,
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_notif_dedupe (dedupe_key),
    INDEX idx_notif_user_read    (user_id, is_read),
    INDEX idx_notif_user_created (user_id, created_at DESC),
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 12. RECIPE COLLECTIONS
-- =====================================================
CREATE TABLE IF NOT EXISTS collections (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT       NOT NULL,
    name        VARCHAR(100) NOT NULL,
    description TEXT         NULL,
    visibility  VARCHAR(20)  NOT NULL DEFAULT 'PRIVATE',
    share_token VARCHAR(64)  NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_coll_share_token (share_token),
    INDEX idx_coll_user (user_id),
    CONSTRAINT fk_coll_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS collection_recipes (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    collection_id BIGINT    NOT NULL,
    recipe_id     BIGINT    NOT NULL,
    added_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_cr_unique (collection_id, recipe_id),
    INDEX idx_cr_recipe (recipe_id),
    CONSTRAINT fk_cr_collection FOREIGN KEY (collection_id) REFERENCES collections(id) ON DELETE CASCADE,
    CONSTRAINT fk_cr_recipe     FOREIGN KEY (recipe_id)     REFERENCES recipes(id)     ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 13. BULK EMAIL
-- =====================================================
CREATE TABLE IF NOT EXISTS email_templates (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    subject    VARCHAR(255) NOT NULL,
    body       TEXT         NOT NULL,
    created_by BIGINT       NULL,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_tpl_name (name),
    CONSTRAINT fk_tpl_creator FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS bulk_email_campaigns (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    template_id      BIGINT       NULL,
    subject          VARCHAR(255) NOT NULL,
    body             TEXT         NOT NULL,
    filter_criteria  TEXT         NULL,
    status           VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    total_recipients INT          NOT NULL DEFAULT 0,
    sent_count       INT          NOT NULL DEFAULT 0,
    failed_count     INT          NOT NULL DEFAULT 0,
    created_by       BIGINT       NULL,
    created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    started_at       TIMESTAMP    NULL,
    completed_at     TIMESTAMP    NULL,
    INDEX idx_campaign_status (status),
    CONSTRAINT fk_camp_template FOREIGN KEY (template_id) REFERENCES email_templates(id) ON DELETE SET NULL,
    CONSTRAINT fk_camp_creator  FOREIGN KEY (created_by)  REFERENCES users(id)           ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS bulk_email_recipients (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    campaign_id   BIGINT       NOT NULL,
    user_id       BIGINT       NULL,
    email         VARCHAR(100) NOT NULL,
    status        VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    error_message TEXT         NULL,
    retry_count   INT          NOT NULL DEFAULT 0,
    sent_at       TIMESTAMP    NULL,
    UNIQUE KEY uk_recip_camp_email (campaign_id, email),
    INDEX idx_recip_camp_status (campaign_id, status),
    CONSTRAINT fk_recip_campaign FOREIGN KEY (campaign_id) REFERENCES bulk_email_campaigns(id) ON DELETE CASCADE,
    CONSTRAINT fk_recip_user     FOREIGN KEY (user_id)     REFERENCES users(id)                ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 14. SITE SETTINGS
-- =====================================================
CREATE TABLE IF NOT EXISTS site_settings (
    setting_key VARCHAR(100) PRIMARY KEY,
    setting_value TEXT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- =====================================================
-- SEED DATA
-- =====================================================

-- Admin mặc định
INSERT INTO users (full_name, email, password, role)
VALUES ('Admin', 'admin@recipe.com', 'admin123', 'ADMIN');

-- Sample tags
INSERT INTO tags (name, slug, color_code) VALUES
('Món Việt',    'mon-viet',    '#e53e3e'),
('Món Âu',      'mon-au',      '#3182ce'),
('Ăn Chay',     'an-chay',     '#38a169'),
('Ăn Kiêng',    'an-kieng',    '#d69e2e'),
('Món Tráng Miệng', 'mon-trang-mieng', '#ed64a6'),
('Nhanh & Dễ',  'nhanh-de',    '#667eea'),
('Healthy',     'healthy',     '#48bb78'),
('Đồ Uống',    'do-uong',     '#4299e1');

-- User chính (Thái Bảo)
INSERT IGNORE INTO users (full_name, email, password, role, avatar_url) VALUES
('Nguyễn Thái Bảo', 'thaibao9714@gmail.com', '123456', 'USER',
 'https://ui-avatars.com/api/?name=Thai+Bao&background=4caf50&color=fff');

-- Vài user phụ
INSERT IGNORE INTO users (full_name, email, password, role, avatar_url) VALUES
('Trần Minh Khoa', 'minhkhoa@example.com', 'pass', 'USER',
 'https://ui-avatars.com/api/?name=Minh+Khoa&background=2196f3&color=fff'),
('Lê Thị Thu Hương', 'thuhuong@example.com', 'pass', 'USER',
 'https://ui-avatars.com/api/?name=Thu+Huong&background=e91e63&color=fff'),
('Phạm Văn Đức', 'phamvanductest@example.com', 'pass', 'USER',
 'https://ui-avatars.com/api/?name=Van+Duc&background=ff9800&color=fff');

-- 3 công thức mẫu riêng tư (bao gồm nutrition data)
INSERT INTO recipes
  (user_id, title, ingredients, instructions, calories, protein, carb, fat, cooking_time, servings,
   image_url, is_public, share_status, share_approved_at)
SELECT id,
  'Phở Bò Hà Nội',
  '500g xương bò, 300g thịt bò, bánh phở, hành tây, gừng, gia vị',
  'Hầm xương 4-6 tiếng. Nướng hành tây và gừng. Trụng phở. Chan nước dùng.',
  450, 35.00, 52.00, 8.50, 360, 4,
  'https://images.unsplash.com/photo-1614631446501-abcf76949a4b?w=800',
  0, NULL, NULL
FROM users WHERE email='thaibao9714@gmail.com' LIMIT 1;

INSERT INTO recipes
  (user_id, title, ingredients, instructions, calories, protein, carb, fat, cooking_time, servings,
   image_url, is_public, share_status, share_approved_at)
SELECT id,
  'Bánh Mì Thịt Nướng',
  'Bánh mì, thịt ba chỉ 300g, đồ chua, dưa leo, rau thơm, tương hoisin',
  'Ướp thịt 1 tiếng. Nướng 180°C 25 phút. Kẹp bánh mì với đồ chua và rau.',
  380, 22.00, 45.00, 12.00, 45, 2,
  'https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=800',
  0, NULL, NULL
FROM users WHERE email='thaibao9714@gmail.com' LIMIT 1;

INSERT INTO recipes
  (user_id, title, ingredients, instructions, calories, protein, carb, fat, cooking_time, servings,
   image_url, is_public, share_status, share_approved_at)
SELECT id,
  'Bún Bò Huế',
  '500g bắp bò, chân giò heo, bún, sả, mắm ruốc, ớt, hành tím',
  'Hầm xương 3 tiếng với sả. Phi mắm ruốc. Nêm nếm. Chan lên bún.',
  520, 40.00, 55.00, 14.00, 240, 5,
  'https://images.unsplash.com/photo-1555126634-323283e090fa?w=800',
  0, NULL, NULL
FROM users WHERE email='thaibao9714@gmail.com' LIMIT 1;

-- Reviews & Replies
INSERT INTO recipe_reviews (recipe_id, user_id, rating, comment, parent_id)
SELECT r.id, u.id, 5, 'Phở này mình nấu theo công thức gia đình, nước dùng trong và ngọt tự nhiên. Rất tự hào!', NULL
FROM recipes r, users u
WHERE r.title='Phở Bò Hà Nội' AND u.email='thaibao9714@gmail.com' LIMIT 1;

INSERT INTO recipe_reviews (recipe_id, user_id, rating, comment, parent_id)
SELECT r.id, u.id, 5, 'Công thức chuẩn vị, mình làm thử lần đầu mà ra đúng vị phở Hà Nội thật sự. 5 sao!', NULL
FROM recipes r, users u
WHERE r.title='Phở Bò Hà Nội' AND u.email='minhkhoa@example.com' LIMIT 1;

INSERT INTO recipe_reviews (recipe_id, user_id, rating, comment, parent_id)
SELECT r.id, u.id, 4, 'Ngon nhưng mình thấy cần thêm ít quế hơn cho phù hợp khẩu vị nhà mình.', NULL
FROM recipes r, users u
WHERE r.title='Phở Bò Hà Nội' AND u.email='thuhuong@example.com' LIMIT 1;

INSERT INTO recipe_reviews (recipe_id, user_id, rating, comment, parent_id)
SELECT r.id, u.id, 5, 'Thịt nướng thơm lừng, đồ chua tự làm giòn giòn ngon lắm. Cả nhà ai cũng thích!', NULL
FROM recipes r, users u
WHERE r.title='Bánh Mì Thịt Nướng' AND u.email='minhkhoa@example.com' LIMIT 1;

INSERT INTO recipe_reviews (recipe_id, user_id, rating, comment, parent_id)
SELECT r.id, u.id, 4, 'Ngon, nhưng mình đổi tương hoisin thành tương sriracha cho thêm cay. Hợp hơn!', NULL
FROM recipes r, users u
WHERE r.title='Bánh Mì Thịt Nướng' AND u.email='thuhuong@example.com' LIMIT 1;

INSERT INTO recipe_reviews (recipe_id, user_id, rating, comment, parent_id)
SELECT r.id, u.id, 5, 'Đậm vị miền Trung, mắm ruốc vừa phải không quá nặng. Tuyệt vời!', NULL
FROM recipes r, users u
WHERE r.title='Bún Bò Huế' AND u.email='phamvanductest@example.com' LIMIT 1;

INSERT INTO recipe_reviews (recipe_id, user_id, rating, comment, parent_id)
SELECT r.id, u.id, 5, 'Công thức này mình được bà ngoại truyền lại. Vị chuẩn Huế 100%!', NULL
FROM recipes r, users u
WHERE r.title='Bún Bò Huế' AND u.email='thaibao9714@gmail.com' LIMIT 1;

INSERT INTO recipe_reviews (recipe_id, user_id, rating, comment, parent_id)
SELECT rr.recipe_id, u.id, 0, 'Cảm ơn bạn đã thử! Mình rất vui khi công thức hợp khẩu vị nhà bạn 🙏', rr.id
FROM recipe_reviews rr, users u
WHERE rr.comment LIKE '%lần đầu mà ra đúng vị phở%' AND u.email='thaibao9714@gmail.com' LIMIT 1;

INSERT INTO recipe_reviews (recipe_id, user_id, rating, comment, parent_id)
SELECT rr.recipe_id, u.id, 0, 'Đúng rồi, mình cũng giảm quế đi thì thấy nhẹ hơn nhiều!', rr.id
FROM recipe_reviews rr, users u
WHERE rr.comment LIKE '%cần thêm ít quế hơn%' AND u.email='minhkhoa@example.com' LIMIT 1;

INSERT INTO recipe_reviews (recipe_id, user_id, rating, comment, parent_id)
SELECT rr.recipe_id, u.id, 0, 'Cảm ơn bạn! Bí quyết là phi mắm ruốc với dầu thật thơm trước khi cho vào nồi 😊', rr.id
FROM recipe_reviews rr, users u
WHERE rr.comment LIKE '%mắm ruốc vừa phải%' AND u.email='thaibao9714@gmail.com' LIMIT 1;

-- Sample comment reports
INSERT INTO reports (reporter_id, target_type, target_id, reason, description, status)
SELECT u.id, 'REVIEW', rr.id, 'Spam / quảng cáo',
       'Bình luận này có vẻ như quảng cáo sản phẩm.', 'PENDING'
FROM users u, recipe_reviews rr
WHERE u.email='phamvanductest@example.com'
  AND rr.comment LIKE '%gia đình%' LIMIT 1;

INSERT INTO reports (reporter_id, target_type, target_id, reason, status, admin_note, processed_by, processed_at)
SELECT u.id, 'REVIEW', rr.id, 'Ngôn từ thô tục',
       'RESOLVED', 'Đã xem xét và xóa nội dung vi phạm.',
       (SELECT id FROM users WHERE email='admin@recipe.com' LIMIT 1),
       NOW()
FROM users u, recipe_reviews rr
WHERE u.email='minhkhoa@example.com'
  AND rr.comment LIKE '%Vị chuẩn Huế%' LIMIT 1;

INSERT INTO site_settings (setting_key, setting_value) VALUES
('banner_title', 'Bếp riêng của bạn'),
('banner_subtitle', 'Lưu công thức, gom vào bộ sưu tập riêng và chia sẻ món ngon vào Vòng Bếp thân thiết.'),
('banner_image_url', 'https://images.unsplash.com/photo-1490645935967-10de6ba17061?w=1400&auto=format&fit=crop&q=80'),
('circle_banner_title', 'Vòng Bếp thân thiết'),
('circle_banner_subtitle', 'Mỗi Vòng Bếp là một group riêng có link mời, thành viên, công thức chia sẻ, bình luận và đánh giá.'),
('logo_url', '/favicon.svg')
ON DUPLICATE KEY UPDATE setting_value = VALUES(setting_value);
