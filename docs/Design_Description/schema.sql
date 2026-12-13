-- ============================================================
-- 数据库设计 DDL — Spring Boot 在线教育平台
-- 数据库: PostgreSQL 18.x（已在 18.7 验证）
-- 生成时间: 2026-11-18
-- 基于: Document_Analysis.md
-- ============================================================

-- 清理已有表（开发阶段使用，生产环境请移除）
-- 顺序 = 逆依赖序：引用他表的净新增表必须排在被引用表之前
DROP TABLE IF EXISTS course_enrollment CASCADE;
DROP TABLE IF EXISTS student CASCADE;
DROP TABLE IF EXISTS admin_class CASCADE;
DROP TABLE IF EXISTS banner CASCADE;
DROP TABLE IF EXISTS orders CASCADE;
DROP TABLE IF EXISTS course CASCADE;
DROP TABLE IF EXISTS category CASCADE;
DROP TABLE IF EXISTS instructor CASCADE;
DROP TABLE IF EXISTS users CASCADE;

-- 清理已有枚举
DROP TYPE IF EXISTS enrollment_status CASCADE;
DROP TYPE IF EXISTS user_role CASCADE;
DROP TYPE IF EXISTS course_status CASCADE;
DROP TYPE IF EXISTS order_status CASCADE;

-- ============================================================
-- 枚举类型定义
-- ============================================================
CREATE TYPE user_role AS ENUM ('admin', 'teacher', 'student');
CREATE TYPE course_status AS ENUM ('draft', 'published', 'archived');
CREATE TYPE order_status AS ENUM ('pending', 'paid', 'cancelled', 'refunded');
CREATE TYPE enrollment_status AS ENUM ('enrolled', 'completed', 'dropped');

-- ============================================================
-- 用户表 (users)
-- 前台学员 + 后台管理员，通过 role 字段区分
-- ============================================================
CREATE TABLE users (
    id          BIGSERIAL PRIMARY KEY,
    username    VARCHAR(50)  NOT NULL UNIQUE,
    password    VARCHAR(200) NOT NULL,  -- BCrypt 加密存储
    email       VARCHAR(100) NOT NULL UNIQUE,
    role        user_role    NOT NULL DEFAULT 'student',
    avatar      VARCHAR(255),
    created_at  TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

COMMENT ON TABLE users IS '用户表：管理员 / 教师 / 学员，通过 role 字段区分（三身份账号源）';
COMMENT ON COLUMN users.role IS 'admin: 管理员, teacher: 教师, student: 学员';
COMMENT ON COLUMN users.password IS 'BCrypt 摘要（60 字符，列宽 VARCHAR(200) 有余量）；演示态登录不校验，仅「修改登录密码」读写';

-- ============================================================
-- 讲师表 (instructor)
-- ============================================================
CREATE TABLE instructor (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT UNIQUE REFERENCES users(id) ON DELETE SET NULL,  -- 登录账号，NULL=仅档案不能登录
    name        VARCHAR(50)  NOT NULL,
    avatar      VARCHAR(255),
    title       VARCHAR(100),           -- 头衔，如"资深Java讲师"
    description TEXT,
    created_at  TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

COMMENT ON TABLE instructor IS '讲师/教师信息表（即 TODO 语义中的「教师」名单主体，无第二张教师表）';
COMMENT ON COLUMN instructor.user_id IS '关联登录账号 users.id（role=teacher，1:1 可空）；账号被删时档案保留（SET NULL）';

-- ============================================================
-- 课程分类表 (category)
-- 支持树形层级结构（parent_id 自引用）
-- ============================================================
CREATE TABLE category (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(50)  NOT NULL,
    parent_id   BIGINT REFERENCES category(id) ON DELETE SET NULL,
    sort_order  INT          DEFAULT 0,
    level       INT          DEFAULT 0,      -- 层级深度，0=根节点
    created_at  TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

COMMENT ON TABLE category IS '课程分类表（支持树形层级）';
COMMENT ON COLUMN category.level IS '层级深度，0 表示根节点';

-- 创建索引加速树形查询
CREATE INDEX idx_category_parent ON category(parent_id);
CREATE INDEX idx_category_sort ON category(sort_order);

-- ============================================================
-- 课程表 (course)
-- 核心业务实体
-- ============================================================
CREATE TABLE course (
    id              BIGSERIAL PRIMARY KEY,
    title           VARCHAR(200) NOT NULL,
    description     TEXT,
    price           DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    credit          DECIMAL(3, 1)  NOT NULL DEFAULT 0.0,  -- 学分：学生已修总学分唯一数据源
    academic_year   VARCHAR(9),                           -- 开课学年 '2024-2025'
    term            SMALLINT,                             -- 开课学期 1=上 2=下
    schedule        VARCHAR(100),                         -- 课表摘要，如「周三 3-4 节 · 教一 204」
    instructor_id   BIGINT NOT NULL REFERENCES instructor(id) ON DELETE RESTRICT,
    category_id     BIGINT REFERENCES category(id) ON DELETE SET NULL,
    status          course_status NOT NULL DEFAULT 'draft',
    cover_image     VARCHAR(255),            -- 封面图
    tags            TEXT[],                  -- PostgreSQL 数组：课程标签
    details         JSONB,                   -- PostgreSQL JSONB：动态字段（章节、评价等）
    created_at      TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_course_credit CHECK (credit >= 0 AND credit <= 20),
    CONSTRAINT ck_course_term CHECK (term IS NULL OR term IN (1, 2)),
    CONSTRAINT ck_course_academic_year CHECK (academic_year IS NULL OR academic_year ~ '^\d{4}-\d{4}$')
);

COMMENT ON TABLE course IS '课程主表';
COMMENT ON COLUMN course.tags IS '课程标签数组（PostgreSQL 数组特性）';
COMMENT ON COLUMN course.details IS '课程动态字段（JSONB，含章节、评价等）';
COMMENT ON COLUMN course.credit IS '学分数（0.5 步进，0 表示不计学分）；学生已修总学分 = 其 completed 且 score>=60 课程的 credit 之和';
COMMENT ON COLUMN course.academic_year IS '开课学年（字符串，字典序即时间序）；学生选课时快照进 course_enrollment';
COMMENT ON COLUMN course.term IS '开课学期：1=上学期, 2=下学期';
COMMENT ON COLUMN course.schedule IS '课表信息摘要（教师「按照课程表信息开设课程」的落点）';
COMMENT ON COLUMN course.status IS 'draft: 草稿, published: 已开设, archived: 已结课归档（教师取消开课即置此态）';

-- 创建索引
CREATE INDEX idx_course_instructor ON course(instructor_id);
CREATE INDEX idx_course_category ON course(category_id);
CREATE INDEX idx_course_status ON course(status);
CREATE INDEX idx_course_price ON course(price);
CREATE INDEX idx_course_title ON course USING gin(to_tsvector('simple', title));

-- 关键字搜索对 description 用的是 ILIKE '%kw%'，btree 帮不上忙，需要 pg_trgm 的三元组 GIN 索引。
-- 整段包在 DO 块里：扩展不可用（未安装 contrib 或权限不足）时降级为顺序扫描并 NOTICE 提示，
-- 绝不因此中断建表——DDL 要在裸库上可重复执行。
DO $$
BEGIN
    CREATE EXTENSION IF NOT EXISTS pg_trgm;
    CREATE INDEX IF NOT EXISTS idx_course_description_trgm
        ON course USING gin (description gin_trgm_ops);
EXCEPTION WHEN OTHERS THEN
    RAISE NOTICE '跳过 description 三元组索引（pg_trgm 不可用）: %', SQLERRM;
END
$$;

-- ============================================================
-- 订单表 (orders)
-- 记录课程购买/支付信息
-- ============================================================
CREATE TABLE orders (
    id              BIGSERIAL PRIMARY KEY,
    order_no        VARCHAR(64)  NOT NULL UNIQUE,  -- 业务订单号
    user_id         BIGINT NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    course_id       BIGINT NOT NULL REFERENCES course(id) ON DELETE RESTRICT,
    amount          DECIMAL(10, 2) NOT NULL,
    status          order_status NOT NULL DEFAULT 'pending',
    pay_time        TIMESTAMP WITH TIME ZONE,
    created_at      TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

COMMENT ON TABLE orders IS '订单/支付记录表';

-- 创建索引
CREATE INDEX idx_orders_user ON orders(user_id);
CREATE INDEX idx_orders_course ON orders(course_id);
CREATE INDEX idx_orders_status ON orders(status);
CREATE INDEX idx_orders_no ON orders(order_no);

-- ============================================================
-- 行政班级表 (admin_class)
-- TODO 教师「按行政班级查看学生均绩及排名」的组织维度载体
-- 不复用 category：category 挂着 WITH RECURSIVE 上溯成环检测与 level 重算
-- （CategoryMapper.xml）这套与班级无关的不变量，且前台分类导航会把班级列出来。
-- ============================================================
CREATE TABLE admin_class (
    id               BIGSERIAL PRIMARY KEY,
    name             VARCHAR(50)  NOT NULL UNIQUE,   -- 如 "计算机 2401"
    grade_year       SMALLINT,                       -- 入学年份
    major            VARCHAR(100),                   -- 所属专业
    head_teacher_id  BIGINT REFERENCES instructor(id) ON DELETE SET NULL,  -- 班主任
    created_at       TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_admin_class_grade_year CHECK (grade_year IS NULL OR grade_year BETWEEN 1949 AND 2999)
);

COMMENT ON TABLE admin_class IS '行政班级表（学生归属的教学管理单位）';
COMMENT ON COLUMN admin_class.head_teacher_id IS '班主任 instructor.id；教师被删除时置空，不连带删班';

CREATE INDEX idx_admin_class_grade ON admin_class(grade_year);

-- ============================================================
-- 学生学籍表 (student)
-- 与 users 1:1；账号字段（username/password/email/avatar）一律留在 users，
-- 本表只存学籍维度，避免双写不一致。
-- total_credits 为派生列：只由「同事务全量重算」维护（StudentMapper.xml 的
-- recomputeTotalCredits），绝不做增量累加 —— 改判不及格/退选/重复录入自动收敛。
-- ============================================================
CREATE TABLE student (
    id               BIGSERIAL PRIMARY KEY,
    user_id          BIGINT UNIQUE REFERENCES users(id) ON DELETE CASCADE,  -- 账号被删则学籍随之删除
    student_no       VARCHAR(32)  NOT NULL UNIQUE,
    name             VARCHAR(50)  NOT NULL,
    gender           VARCHAR(4),
    class_id         BIGINT REFERENCES admin_class(id) ON DELETE SET NULL,
    enrollment_year  SMALLINT,
    phone            VARCHAR(20),
    total_credits    DECIMAL(6, 1) NOT NULL DEFAULT 0.0,
    created_at       TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_student_enrollment_year CHECK (enrollment_year IS NULL OR enrollment_year BETWEEN 1949 AND 2999)
);

COMMENT ON TABLE student IS '学生学籍表（管理员维护的学生名单主体）';
COMMENT ON COLUMN student.user_id IS '关联登录账号 users.id（role=student）；管理员新增学生时同事务建账号并回填';
COMMENT ON COLUMN student.total_credits IS '已修总学分：completed 且 score >= 60 的课程 credit 之和，录入成绩同事务全量重算';

CREATE INDEX idx_student_class ON student(class_id);
CREATE INDEX idx_student_year ON student(enrollment_year);

-- ============================================================
-- 选课与成绩表 (course_enrollment)
-- 一表两职：选课事实 + 该选课的成绩（严格 1:1、生命周期重合，分表会让业务键重复存储并可漂移）。
-- 不复用 orders（支付流水：order_no/amount/pay_time/order_status，无学年学期成绩维度，
-- 且 CourseMapperIT 已把「orders=支付」钉成契约）。
-- 退选写状态位不删行；已录成绩的选课不允许退选 ⇒ dropped 行 score 恒为 NULL。
-- ============================================================
CREATE TABLE course_enrollment (
    id              BIGSERIAL PRIMARY KEY,
    student_id      BIGINT NOT NULL REFERENCES student(id) ON DELETE RESTRICT,
    course_id       BIGINT NOT NULL REFERENCES course(id) ON DELETE RESTRICT,
    academic_year   VARCHAR(9) NOT NULL,          -- 选课时从 course.academic_year 快照拷贝
    term            SMALLINT NOT NULL DEFAULT 1,
    status          enrollment_status NOT NULL DEFAULT 'enrolled',
    score           DECIMAL(5, 2),                -- NULL = 未录入
    graded_by       BIGINT REFERENCES instructor(id) ON DELETE SET NULL,
    graded_at       TIMESTAMP WITH TIME ZONE,
    created_at      TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    -- 同一学生同一课程同一学年同一学期只能一条 ⇒ 重复选课与重复录分天然被拒
    CONSTRAINT uk_enrollment UNIQUE (student_id, course_id, academic_year, term),
    CONSTRAINT ck_enrollment_term CHECK (term IN (1, 2)),
    CONSTRAINT ck_enrollment_academic_year CHECK (academic_year ~ '^\d{4}-\d{4}$'),
    CONSTRAINT ck_enrollment_score CHECK (score IS NULL OR (score >= 0 AND score <= 100)),
    -- 领域不变量：判为已修完必须有成绩
    CONSTRAINT ck_enrollment_completed_score CHECK (status <> 'completed' OR score IS NOT NULL)
);

COMMENT ON TABLE course_enrollment IS '选课与成绩表（退选是状态位不删行，保留按学年查询的成绩历史）';
COMMENT ON COLUMN course_enrollment.academic_year IS '学年快照：课程后续改期不影响历史成绩查询';
COMMENT ON COLUMN course_enrollment.status IS 'enrolled: 在选, completed: 已录入成绩, dropped: 已退选（score 恒为 NULL）';
COMMENT ON COLUMN course_enrollment.score IS '百分制成绩；>= 60 才使该课程学分支计入学生已修总学分';
COMMENT ON COLUMN course_enrollment.graded_by IS '录分教师 instructor.id（归属审计）；教师被删时置空';

CREATE INDEX idx_enrollment_student ON course_enrollment(student_id);
CREATE INDEX idx_enrollment_course ON course_enrollment(course_id);
CREATE INDEX idx_enrollment_year ON course_enrollment(academic_year);
CREATE INDEX idx_enrollment_status ON course_enrollment(status);
-- 单门成绩排名：先按 (course_id, academic_year) 等值命中，部分索引排除未录分行
CREATE INDEX idx_enrollment_course_year_score ON course_enrollment(course_id, academic_year, score DESC)
    WHERE score IS NOT NULL;

-- ============================================================
-- 首页轮播表 (banner)
-- 后台可维护的首页 carousel 文案与跳转
-- ============================================================
CREATE TABLE banner (
    id          BIGSERIAL PRIMARY KEY,
    title       VARCHAR(100) NOT NULL,
    subtitle    VARCHAR(200),
    link_url    VARCHAR(255),           -- 站内相对路径（如 /courses），NULL 表示不可点击
    sort_order  INT          DEFAULT 0,
    enabled     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

COMMENT ON TABLE banner IS '首页轮播表（后台自定义）';
COMMENT ON COLUMN banner.link_url IS '点击跳转的站内相对路径，NULL 为纯展示';

CREATE INDEX idx_banner_sort ON banner(sort_order);
CREATE INDEX idx_banner_enabled ON banner(enabled);

-- ============================================================
-- 外键约束补充（category 自引用）
-- ============================================================
ALTER TABLE category
    ADD CONSTRAINT fk_category_parent
    FOREIGN KEY (parent_id) REFERENCES category(id) ON DELETE SET NULL;

-- ============================================================
-- 触发器：自动更新 updated_at
-- ============================================================
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ language 'plpgsql';

CREATE TRIGGER update_users_updated_at BEFORE UPDATE ON users
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_instructor_updated_at BEFORE UPDATE ON instructor
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_category_updated_at BEFORE UPDATE ON category
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_course_updated_at BEFORE UPDATE ON course
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_orders_updated_at BEFORE UPDATE ON orders
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_banner_updated_at BEFORE UPDATE ON banner
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_admin_class_updated_at BEFORE UPDATE ON admin_class
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_student_updated_at BEFORE UPDATE ON student
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_course_enrollment_updated_at BEFORE UPDATE ON course_enrollment
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

-- ============================================================
-- 初始数据（可选）
-- ============================================================
-- 演示账号：口令统一 123456（仅演示值，登录页不校验密码；「修改登录密码」会真实 encode 写库）
-- 摘要已实测：BCrypt cost=10 / $2a 前缀 / 60 字符，matches("123456") == true
-- ⚠️ admin 必须是第一行：CourseMapperIT.insertOrderFor 取 id 最小的 users 行，依赖它仍是 admin
INSERT INTO users (username, password, email, role) VALUES
('admin',     '$2a$10$Arc3sNUONa1/UYC22DYTZOcIl4mzrOOvoeeJ6e5/3AinSrMZYcnDa', 'admin@example.com',     'admin'),
('teacher01', '$2a$10$Arc3sNUONa1/UYC22DYTZOcIl4mzrOOvoeeJ6e5/3AinSrMZYcnDa', 'zhang@example.com',     'teacher'),
('teacher02', '$2a$10$Arc3sNUONa1/UYC22DYTZOcIl4mzrOOvoeeJ6e5/3AinSrMZYcnDa', 'li@example.com',        'teacher'),
('student01', '$2a$10$Arc3sNUONa1/UYC22DYTZOcIl4mzrOOvoeeJ6e5/3AinSrMZYcnDa', 'stu001@example.com',    'student'),
('student02', '$2a$10$Arc3sNUONa1/UYC22DYTZOcIl4mzrOOvoeeJ6e5/3AinSrMZYcnDa', 'stu002@example.com',    'student');

-- 示例分类
INSERT INTO category (name, parent_id, sort_order, level) VALUES
('前端开发', NULL, 10, 0),
('后端开发', NULL, 20, 0),
('Java', 2, 10, 1),
('Python', 2, 20, 1);

-- 示例讲师
INSERT INTO instructor (name, title, description) VALUES
('张老师', '资深Java讲师', '10年Java开发经验，擅长Spring生态'),
('李老师', '全栈工程师', '精通Vue + Spring Boot，注重实战');

-- 示例课程
INSERT INTO course (title, description, price, instructor_id, category_id, status, tags) VALUES
('Spring Boot 从入门到精通', '系统学习Spring Boot框架，掌握企业级开发', 99.99, 1, 3, 'published', ARRAY['Spring', 'Java', '后端']),
('Vue 3 实战教程', 'Vue 3 + Element Plus 构建后台管理系统', 69.99, 2, 1, 'published', ARRAY['Vue', '前端', 'Element Plus']);

-- 首页轮播（原前端硬编码文案迁入，保持默认展示不变）
INSERT INTO banner (title, subtitle, link_url, sort_order, enabled) VALUES
('在线教育平台', '精选名师课程，随时随地学习', '/courses', 10, TRUE),
('课程浏览', '按分类、讲师快速找到想要的课程', '/instructors', 20, TRUE),
('后台管理', '讲师 / 分类 / 课程一站式维护', '/admin', 30, TRUE);

-- ============================================================
-- v0.4.0 角色分层演示种子（只落净新增三表 + users 新行 + 既有行的列回填）
-- 断言纪律：Ring B 新用例一律按业务键（student_no / username / title）定位，绝不裸数总数
-- ============================================================

-- 教师名单 ↔ 登录账号：按 id 升序把既有 2 位教师挂到 teacher01/teacher02。
-- 用 UPDATE 而非新增 instructor 行（否则打红 InstructorMapperIT 的表/行数断言）；
-- 不按姓名匹配——姓名一变或种子顺序一变就会静默挂错人。
UPDATE instructor i SET user_id = u.id
FROM (SELECT id, ROW_NUMBER() OVER (ORDER BY id) AS rn FROM instructor) r
JOIN users u ON u.username = 'teacher0' || r.rn
WHERE i.id = r.id AND r.rn <= 2;

-- 行政班级
INSERT INTO admin_class (name, grade_year, major, head_teacher_id) VALUES
('计算机 2401', 2024, '计算机科学与技术', (SELECT MIN(id) FROM instructor)),
('软件工程 2402', 2024, '软件工程',       (SELECT id FROM instructor ORDER BY id OFFSET 1 LIMIT 1));

-- 学生学籍（S2024001/002 有关联账号可登录演示，其余为无账号档案，覆盖 user_id IS NULL 分支；
-- S2024008 故意无班级，支撑「未分班」名单与排名分支）
INSERT INTO student (user_id, student_no, name, gender, class_id, enrollment_year) VALUES
((SELECT id FROM users WHERE username = 'student01'), 'S2024001', '王小明', '男', 1, 2024),
((SELECT id FROM users WHERE username = 'student02'), 'S2024002', '李思',   '女', 1, 2024),
(NULL, 'S2024003', '张慧', '女', 1, 2024),
(NULL, 'S2024004', '陈立', '男', 1, 2024),
(NULL, 'S2024005', '刘悦', '女', 2, 2024),
(NULL, 'S2024006', '赵敏', '女', 2, 2024),
(NULL, 'S2024007', '孙浩', '男', 2, 2024),
(NULL, 'S2024008', '周妍', '女', NULL, 2024);

-- 给既有种子课程补开课信息（course 行本身一字不动，避免任何行数/内容断言漂移）
UPDATE course SET credit = 4.0, academic_year = '2024-2025', term = 1,
                  schedule = '周三 3-4 节 · 教一 204'
WHERE title = 'Spring Boot 从入门到精通';
UPDATE course SET credit = 3.0, academic_year = '2024-2025', term = 2,
                  schedule = '周五 1-2 节 · 教二 305'
WHERE title = 'Vue 3 实战教程';

-- 选课 + 成绩：覆盖 并列(95/95)、及格线临界(60/59)、未录分、已退选、跨学年、未分班 六类演示分支
INSERT INTO course_enrollment (student_id, course_id, academic_year, term, status, score, graded_by, graded_at)
SELECT s.id, c.id, v.academic_year, v.term, v.status::enrollment_status, v.score,
       NULLIF(v.graded_by, 0),
       CASE WHEN v.score IS NULL THEN NULL ELSE CURRENT_TIMESTAMP END
FROM (VALUES
    ('S2024001', 'Spring Boot 从入门到精通', '2024-2025', 1, 'completed', 95.00::DECIMAL(5,2), 1),
    ('S2024002', 'Spring Boot 从入门到精通', '2024-2025', 1, 'completed', 95.00, 1),  -- 与上一行并列 → RANK 1,1,3
    ('S2024003', 'Spring Boot 从入门到精通', '2024-2025', 1, 'completed', 88.00, 1),
    ('S2024004', 'Spring Boot 从入门到精通', '2024-2025', 1, 'completed', 59.00, 1),  -- 不及格，不计学分
    ('S2024005', 'Spring Boot 从入门到精通', '2024-2025', 1, 'enrolled',  NULL,      0),  -- 未录分，不入排名
    ('S2024006', 'Spring Boot 从入门到精通', '2024-2025', 1, 'dropped',   NULL,      0),  -- 退选保留行
    ('S2024001', 'Vue 3 实战教程',           '2024-2025', 2, 'completed', 85.00, 2),
    ('S2024002', 'Vue 3 实战教程',           '2024-2025', 2, 'completed', 60.00, 2),  -- 及格线临界值，计入学分
    ('S2024003', 'Vue 3 实战教程',           '2024-2025', 2, 'completed', 70.00, 2),
    ('S2024007', 'Spring Boot 从入门到精通', '2023-2024', 1, 'completed', 78.00, 1),  -- 上一学年有行
    ('S2024008', 'Vue 3 实战教程',           '2023-2024', 1, 'completed', 90.00, 2)   -- 未分班学生
) AS v(no, course_title, academic_year, term, status, score, graded_by)
JOIN student s ON s.student_no = v.no
JOIN course c ON c.title = v.course_title;

-- 回填派生列：与 StudentMapper.xml 的 recomputeTotalCredits 逐字同口径（保证种子自洽）
-- 期望值：S2024001 = 4.0+3.0 = 7.0；S2024002 = 4.0+3.0 = 7.0；S2024003 = 4.0+3.0 = 7.0；
--         S2024004 = 0.0（59 不及格）；S2024005 = 0.0（未录分）；S2024006 = 0.0（dropped）；
--         S2024007 = 4.0；S2024008 = 3.0
UPDATE student s SET total_credits = (
    SELECT COALESCE(SUM(c.credit), 0)
    FROM course_enrollment e
    JOIN course c ON c.id = e.course_id
    WHERE e.student_id = s.id
      AND e.status = 'completed'::enrollment_status
      AND e.score >= 60
);
