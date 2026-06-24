INSERT INTO candidates (
    id, name, email, phone, position, pos_label, city, telegram,
    total_exp, stack, education, verdict, summary, criteria,
    experience, questions, status, created_at, updated_at
)
VALUES
(
    'ivanov', 'Иванов Иван Иванович', 'ivanov@email.com', '+996 700 111111',
    'java-middle', 'Java — ведущий программист', 'Бишкек', '@ivanov', '~3.5 г.',
    'Java, Spring Boot, PostgreSQL, Kafka', 'КНУ, Информатика', 'PARTIAL',
    'Backend-разработчик с коммерческим опытом.',
    '[{"key":"java_spring","result":"OK","comment":"Spring Boot — 3 года"}]',
    '[{"period":"2022-01 — н.в.","company":"TechCorp","title":"Java Developer","duration":"3 г."}]',
    '["Как работали с Kafka?"]', 'NEW',
    '2026-06-01T08:00:00Z', '2026-06-01T08:00:00Z'
),
(
    'petrova', 'Петрова Анна Сергеевна', 'petrova@email.com', '+996 700 111112',
    'java-middle', 'Java — ведущий программист', 'Ош', '@petrova', '4 г.',
    'Java, Spring, PostgreSQL, Docker', 'КРСУ', 'FIT',
    'Подходит по основным требованиям.', '[]', '[]', '[]', 'IN_REVIEW',
    '2026-06-02T08:00:00Z', '2026-06-05T08:00:00Z'
),
(
    'sidorov', 'Сидоров Алексей Павлович', 'sidorov@email.com', '+996 700 111113',
    'java-middle', 'Java — ведущий программист', 'Бишкек', '@sidorov', '5 г.',
    'Java, Kafka, Kubernetes', 'КТУ Манас', 'FIT',
    'Сильный опыт backend-разработки.', '[]', '[]', '[]', 'INVITED',
    '2026-06-03T08:00:00Z', '2026-06-07T08:00:00Z'
),
(
    'kim', 'Ким Диана Романовна', 'kim@email.com', '+996 700 111114',
    'qa-middle', 'QA Middle', 'Бишкек', '@kim', '3 г.',
    'Java, Selenium, REST Assured', 'АУЦА', 'PARTIAL',
    'Часть опыта соответствует позиции.', '[]', '[]', '[]', 'REJECTED',
    '2026-06-04T08:00:00Z', '2026-06-08T08:00:00Z'
),
(
    'omarov', 'Омаров Тимур Бакытович', 'omarov@email.com', '+996 700 111115',
    'java-senior', 'Java Senior', 'Бишкек', '@omarov', '7 г.',
    'Java, Spring, Kafka, PostgreSQL, Kubernetes', 'КНУ', 'FIT',
    'Опыт выше требований.', '[]', '[]', '[]', 'APPROVED',
    '2026-06-05T08:00:00Z', '2026-06-10T08:00:00Z'
),
(
    'abdyldaev', 'Абдылдаев Нурсултан Кубатович', 'abdyldaev@email.com', '+996 700 111116',
    'java-middle', 'Java — ведущий программист', 'Нарын', '@abdyldaev', '2 г.',
    'Java, Spring MVC, MySQL', 'КГУСТА', 'NO_FIT',
    'Недостаточно требуемого опыта.', '[]', '[]', '[]', 'NEW',
    '2026-06-06T08:00:00Z', '2026-06-06T08:00:00Z'
),
(
    'lee', 'Ли Артём Викторович', 'lee@email.com', '+996 700 111117',
    'devops-middle', 'DevOps Middle', 'Бишкек', '@lee', '4 г.',
    'Docker, Kubernetes, GitLab CI', 'КРСУ', 'PARTIAL',
    'Смежный профиль.', '[]', '[]', '[]', 'IN_REVIEW',
    '2026-06-07T08:00:00Z', '2026-06-09T08:00:00Z'
),
(
    'ismailova', 'Исмаилова Айдана Азаматовна', 'ismailova@email.com', '+996 700 111118',
    'java-middle', 'Java — ведущий программист', 'Ош', '@ismailova', '4.5 г.',
    'Java, Spring Boot, PostgreSQL, JUnit', 'ОшГУ', 'FIT',
    'Хорошее соответствие.', '[]', '[]', '[]', 'INVITED',
    '2026-06-08T08:00:00Z', '2026-06-11T08:00:00Z'
),
(
    'toktogulov', 'Токтогулов Азамат Мирланович', 'toktogulov@email.com', '+996 700 111119',
    'frontend-middle', 'Frontend Middle', 'Бишкек', '@toktogulov', '3 г.',
    'Angular, TypeScript, RxJS', 'КНУ', 'NO_FIT',
    'Профиль не соответствует Java-позиции.', '[]', '[]', '[]', 'REJECTED',
    '2026-06-09T08:00:00Z', '2026-06-12T08:00:00Z'
),
(
    'zhang', 'Чжан Мария Олеговна', 'zhang@email.com', '+996 700 111120',
    'java-middle', 'Java — ведущий программист', 'Бишкек', '@zhang', '3 г.',
    'Java, Spring Boot, PostgreSQL', 'АУЦА', 'PARTIAL',
    'Нужно уточнить опыт Kafka.', '[]', '[]', '["Какой опыт с Kafka?"]', 'NEW',
    '2026-06-10T08:00:00Z', '2026-06-10T08:00:00Z'
),
(
    'usupov', 'Усупов Данияр Эркинович', 'usupov@email.com', '+996 700 111121',
    'java-junior', 'Java Junior', 'Талас', '@usupov', '1 г.',
    'Java, Spring Data', 'КГТУ', 'NO_FIT',
    'Уровень ниже требуемого.', '[]', '[]', '[]', 'NEW',
    '2026-06-11T08:00:00Z', '2026-06-11T08:00:00Z'
),
(
    'mambetova', 'Мамбетова Элина Руслановна', 'mambetova@email.com', '+996 700 111122',
    'java-middle', 'Java — ведущий программист', 'Бишкек', '@mambetova', '5 г.',
    'Java, Spring Boot, Kafka, PostgreSQL, Testcontainers', 'КРСУ', 'FIT',
    'Полное соответствие требованиям.', '[]', '[]', '[]', 'IN_REVIEW',
    '2026-06-12T08:00:00Z', '2026-06-13T08:00:00Z'
);


UPDATE candidates
SET total_exp_months = CASE id
    WHEN 'ivanov' THEN 42
    WHEN 'petrova' THEN 48
    WHEN 'sidorov' THEN 60
    WHEN 'kim' THEN 36
    WHEN 'omarov' THEN 84
    WHEN 'abdyldaev' THEN 24
    WHEN 'lee' THEN 48
    WHEN 'ismailova' THEN 54
    WHEN 'toktogulov' THEN 36
    WHEN 'zhang' THEN 36
    WHEN 'usupov' THEN 12
    WHEN 'mambetova' THEN 60
    ELSE 0
END;
