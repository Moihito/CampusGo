-- ============================================================
-- CampusGo demo data
-- Repeatable import script. It does not delete or update
-- existing users, roles, categories, registrations, or activities.
-- ============================================================

USE campusgo;

SET NAMES utf8mb4;

-- Academic lecture
INSERT INTO activity (
    title,
    summary,
    content,
    cover_image,
    category_id,
    organizer_id,
    organizer_name,
    location,
    registration_start_time,
    registration_end_time,
    activity_start_time,
    activity_end_time,
    max_participants,
    registration_count,
    check_in_count,
    status,
    audit_remark,
    publish_time
)
SELECT
    'CampusGo Demo - AI 学术讲座',
    '面向全校学生的人工智能主题讲座，分享大模型时代的学习方法与项目实践。',
    '本场讲座将围绕人工智能基础、大模型应用、校园创新项目实践三个部分展开。适合对技术、科研和创新实践感兴趣的同学参加。',
    NULL,
    c.id,
    u.id,
    'CampusGo 校园活动中心',
    '图书馆报告厅',
    DATE_SUB(NOW(), INTERVAL 1 DAY),
    DATE_ADD(NOW(), INTERVAL 6 DAY),
    DATE_ADD(NOW(), INTERVAL 8 DAY),
    DATE_ADD(NOW(), INTERVAL 8 DAY) + INTERVAL 2 HOUR,
    120,
    0,
    0,
    2,
    'demo published',
    NOW()
FROM sys_user u
JOIN activity_category c ON c.category_name = '学术讲座'
WHERE u.username = 'admin'
  AND NOT EXISTS (
      SELECT 1 FROM activity a WHERE a.title = 'CampusGo Demo - AI 学术讲座'
  );

-- Culture and sports
INSERT INTO activity (
    title,
    summary,
    content,
    cover_image,
    category_id,
    organizer_id,
    organizer_name,
    location,
    registration_start_time,
    registration_end_time,
    activity_start_time,
    activity_end_time,
    max_participants,
    registration_count,
    check_in_count,
    status,
    audit_remark,
    publish_time
)
SELECT
    'CampusGo Demo - 校园荧光夜跑',
    '在操场完成轻松友好的夜跑打卡，结识同伴，感受校园运动氛围。',
    '活动设置热身、分组夜跑、完赛纪念三个环节。请同学们穿着舒适运动鞋，并提前到场签到。',
    NULL,
    c.id,
    u.id,
    'CampusGo 校园活动中心',
    '东区田径场',
    DATE_SUB(NOW(), INTERVAL 1 DAY),
    DATE_ADD(NOW(), INTERVAL 5 DAY),
    DATE_ADD(NOW(), INTERVAL 7 DAY),
    DATE_ADD(NOW(), INTERVAL 7 DAY) + INTERVAL 3 HOUR,
    200,
    0,
    0,
    2,
    'demo published',
    NOW()
FROM sys_user u
JOIN activity_category c ON c.category_name = '文体活动'
WHERE u.username = 'admin'
  AND NOT EXISTS (
      SELECT 1 FROM activity a WHERE a.title = 'CampusGo Demo - 校园荧光夜跑'
  );

-- Volunteer service
INSERT INTO activity (
    title,
    summary,
    content,
    cover_image,
    category_id,
    organizer_id,
    organizer_name,
    location,
    registration_start_time,
    registration_end_time,
    activity_start_time,
    activity_end_time,
    max_participants,
    registration_count,
    check_in_count,
    status,
    audit_remark,
    publish_time
)
SELECT
    'CampusGo Demo - 图书馆志愿服务',
    '参与图书整理、读者引导与文明阅读宣传，体验校园公共服务。',
    '志愿者将在工作人员带领下完成图书归架、阅读区秩序维护、读者咨询引导等任务。活动结束后可获得志愿服务记录。',
    NULL,
    c.id,
    u.id,
    'CampusGo 校园活动中心',
    '校图书馆一层大厅',
    DATE_SUB(NOW(), INTERVAL 2 DAY),
    DATE_ADD(NOW(), INTERVAL 4 DAY),
    DATE_ADD(NOW(), INTERVAL 6 DAY),
    DATE_ADD(NOW(), INTERVAL 6 DAY) + INTERVAL 4 HOUR,
    40,
    0,
    0,
    2,
    'demo published',
    NOW()
FROM sys_user u
JOIN activity_category c ON c.category_name = '志愿服务'
WHERE u.username = 'admin'
  AND NOT EXISTS (
      SELECT 1 FROM activity a WHERE a.title = 'CampusGo Demo - 图书馆志愿服务'
  );

-- Innovation and entrepreneurship
INSERT INTO activity (
    title,
    summary,
    content,
    cover_image,
    category_id,
    organizer_id,
    organizer_name,
    location,
    registration_start_time,
    registration_end_time,
    activity_start_time,
    activity_end_time,
    max_participants,
    registration_count,
    check_in_count,
    status,
    audit_remark,
    publish_time
)
SELECT
    'CampusGo Demo - 创新创业路演训练营',
    '帮助项目团队梳理商业计划、优化路演表达，并获得导师现场反馈。',
    '训练营包含项目展示、导师点评、商业模式梳理和路演表达训练。欢迎有创新创业项目或比赛计划的同学报名。',
    NULL,
    c.id,
    u.id,
    'CampusGo 校园活动中心',
    '创新创业学院 204 路演厅',
    DATE_SUB(NOW(), INTERVAL 1 DAY),
    DATE_ADD(NOW(), INTERVAL 8 DAY),
    DATE_ADD(NOW(), INTERVAL 10 DAY),
    DATE_ADD(NOW(), INTERVAL 10 DAY) + INTERVAL 3 HOUR,
    60,
    0,
    0,
    2,
    'demo published',
    NOW()
FROM sys_user u
JOIN activity_category c ON c.category_name = '创新创业'
WHERE u.username = 'admin'
  AND NOT EXISTS (
      SELECT 1 FROM activity a WHERE a.title = 'CampusGo Demo - 创新创业路演训练营'
  );

-- Competition
INSERT INTO activity (
    title,
    summary,
    content,
    cover_image,
    category_id,
    organizer_id,
    organizer_name,
    location,
    registration_start_time,
    registration_end_time,
    activity_start_time,
    activity_end_time,
    max_participants,
    registration_count,
    check_in_count,
    status,
    audit_remark,
    publish_time
)
SELECT
    'CampusGo Demo - 校园产品设计挑战赛',
    '围绕校园生活场景提出产品方案，进行团队协作、原型设计与最终答辩。',
    '挑战赛鼓励跨专业组队参赛。参赛团队需要在活动现场完成问题定义、方案设计、原型展示和答辩交流。',
    NULL,
    c.id,
    u.id,
    'CampusGo 校园活动中心',
    '综合教学楼 B301',
    DATE_SUB(NOW(), INTERVAL 1 DAY),
    DATE_ADD(NOW(), INTERVAL 9 DAY),
    DATE_ADD(NOW(), INTERVAL 12 DAY),
    DATE_ADD(NOW(), INTERVAL 12 DAY) + INTERVAL 5 HOUR,
    80,
    0,
    0,
    2,
    'demo published',
    NOW()
FROM sys_user u
JOIN activity_category c ON c.category_name = '比赛竞赛'
WHERE u.username = 'admin'
  AND NOT EXISTS (
      SELECT 1 FROM activity a WHERE a.title = 'CampusGo Demo - 校园产品设计挑战赛'
  );
