-- =====================================================================
-- Система запоминания информации: физическая модель БД (PostgreSQL)
-- Все TIMESTAMP хранятся в UTC.
-- =====================================================================

-- ---------- Учётные записи ----------
CREATE TABLE users (
    user_id   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username  VARCHAR(50)  NOT NULL UNIQUE,
    password  VARCHAR(255) NOT NULL,                 -- хеш BCrypt
    role      VARCHAR(20)  NOT NULL DEFAULT 'ROLE_USER'
              CHECK (role IN ('ROLE_USER', 'ROLE_ADMIN')),
    is_active BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE profiles (
    user_id            BIGINT PRIMARY KEY REFERENCES users (user_id) ON DELETE CASCADE,
    email              VARCHAR(255) NOT NULL UNIQUE,
    current_streak     INTEGER      NOT NULL DEFAULT 0,
    longest_streak     INTEGER      NOT NULL DEFAULT 0,
    last_activity_date DATE,
    xp_points          INTEGER      NOT NULL DEFAULT 0,
    daily_new_cards    INTEGER      NOT NULL DEFAULT 20,
    reminders_enabled  BOOLEAN      NOT NULL DEFAULT TRUE,
    reminder_time      TIME,
    created_at         TIMESTAMP    NOT NULL DEFAULT (now() AT TIME ZONE 'UTC')
);

-- ---------- Учебный контент ----------
CREATE TABLE card_types (
    card_type_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name         VARCHAR(30) NOT NULL UNIQUE
);

CREATE TABLE decks (
    deck_id     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    title       VARCHAR(100) NOT NULL,
    description TEXT,
    is_public   BOOLEAN      NOT NULL DEFAULT FALSE,
    is_system   BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP    NOT NULL DEFAULT (now() AT TIME ZONE 'UTC')
);

CREATE TABLE flashcards (
    card_id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    deck_id         BIGINT    NOT NULL REFERENCES decks (deck_id) ON DELETE CASCADE,
    card_type_id    BIGINT    NOT NULL REFERENCES card_types (card_type_id),
    question        TEXT      NOT NULL,
    answer          TEXT      NOT NULL,
    expected_answer TEXT,                              -- только для карточек с вводом ответа
    created_at      TIMESTAMP NOT NULL DEFAULT (now() AT TIME ZONE 'UTC')
);
CREATE INDEX idx_flashcards_deck ON flashcards (deck_id);

CREATE TABLE tags (
    tag_id  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT      NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    name    VARCHAR(20) NOT NULL,
    CONSTRAINT uq_tags_user_name UNIQUE (user_id, name)
);

CREATE TABLE card_tags (
    card_id BIGINT NOT NULL REFERENCES flashcards (card_id) ON DELETE CASCADE,
    tag_id  BIGINT NOT NULL REFERENCES tags (tag_id) ON DELETE CASCADE,
    PRIMARY KEY (card_id, tag_id)
);

CREATE TABLE user_favorites (
    user_id  BIGINT    NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    card_id  BIGINT    NOT NULL REFERENCES flashcards (card_id) ON DELETE CASCADE,
    added_at TIMESTAMP NOT NULL DEFAULT (now() AT TIME ZONE 'UTC'),
    PRIMARY KEY (user_id, card_id)
);

CREATE TABLE user_decks (
    user_id       BIGINT    NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    deck_id       BIGINT    NOT NULL REFERENCES decks (deck_id) ON DELETE CASCADE,
    subscribed_at TIMESTAMP NOT NULL DEFAULT (now() AT TIME ZONE 'UTC'),
    PRIMARY KEY (user_id, deck_id)
);

-- ---------- Прогресс ----------
CREATE TABLE user_card_progress (
    progress_id      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id          BIGINT           NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    card_id          BIGINT           NOT NULL REFERENCES flashcards (card_id) ON DELETE CASCADE,
    status           VARCHAR(10)      NOT NULL DEFAULT 'NEW'
                     CHECK (status IN ('NEW', 'LEARNING', 'REVIEW')),
    repetitions      INTEGER          NOT NULL DEFAULT 0,
    interval_days    INTEGER          NOT NULL DEFAULT 0,
    ease_factor      DOUBLE PRECISION NOT NULL DEFAULT 2.5,
    last_reviewed_at TIMESTAMP,
    next_review_at   TIMESTAMP,
    CONSTRAINT uq_progress_user_card UNIQUE (user_id, card_id)
);
CREATE INDEX idx_progress_user_next_review ON user_card_progress (user_id, next_review_at);

-- ---------- История занятий ----------
CREATE TABLE study_sessions (
    session_id  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     BIGINT    NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    start_time  TIMESTAMP NOT NULL DEFAULT (now() AT TIME ZONE 'UTC'),
    end_time    TIMESTAMP,
    total_cards INTEGER   NOT NULL DEFAULT 0
);
CREATE INDEX idx_sessions_user ON study_sessions (user_id);

CREATE TABLE session_logs (
    log_id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    session_id    BIGINT    NOT NULL REFERENCES study_sessions (session_id) ON DELETE CASCADE,
    card_id       BIGINT    REFERENCES flashcards (card_id) ON DELETE SET NULL,  -- история сохраняется
    user_input    TEXT,
    is_correct    BOOLEAN   NOT NULL,
    quality_grade SMALLINT  NOT NULL CHECK (quality_grade BETWEEN 0 AND 5),
    reviewed_at   TIMESTAMP NOT NULL DEFAULT (now() AT TIME ZONE 'UTC')
);
CREATE INDEX idx_logs_session ON session_logs (session_id);

-- ---------- Достижения ----------
CREATE TABLE achievements (
    achievement_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title          VARCHAR(100) NOT NULL,
    description    TEXT,
    icon_url       VARCHAR(255),
    condition_type VARCHAR(20)  NOT NULL
                   CHECK (condition_type IN ('STREAK', 'XP', 'CARDS_REVIEWED')),
    threshold      INTEGER      NOT NULL
);

CREATE TABLE user_achievements (
    user_id        BIGINT    NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    achievement_id BIGINT    NOT NULL REFERENCES achievements (achievement_id) ON DELETE CASCADE,
    earned_at      TIMESTAMP NOT NULL DEFAULT (now() AT TIME ZONE 'UTC'),
    PRIMARY KEY (user_id, achievement_id)
);

-- ---------- Начальные данные справочников ----------
INSERT INTO card_types (name) VALUES ('Вопрос - ответ'), ('С вводом ответа');

INSERT INTO achievements (title, description, condition_type, threshold) VALUES
    ('Три дня подряд',      'Занимайтесь 3 дня подряд',          'STREAK',         3),
    ('Неделя без пропусков','Занимайтесь 7 дней подряд',         'STREAK',         7),
    ('Первые 100 XP',       'Наберите 100 очков опыта',          'XP',           100),
    ('Сто карточек',        'Повторите 100 карточек',            'CARDS_REVIEWED',100);
