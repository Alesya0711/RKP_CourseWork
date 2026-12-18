package com.example.memorizer.web;

import com.example.memorizer.domain.enums.ConditionType;

import java.util.LinkedHashMap;
import java.util.Map;

/** Русские названия условий достижений для интерфейса (ключ: имя значения перечисления). */
final class ConditionLabels {

    static final Map<String, String> LABELS = new LinkedHashMap<>();

    static {
        LABELS.put(ConditionType.STREAK.name(), "Серия дней подряд");
        LABELS.put(ConditionType.XP.name(), "Очки опыта (XP)");
        LABELS.put(ConditionType.CARDS_REVIEWED.name(), "Число повторённых карточек");
    }

    private ConditionLabels() {
    }
}
