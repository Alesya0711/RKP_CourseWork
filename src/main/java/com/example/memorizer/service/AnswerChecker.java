package com.example.memorizer.service;

import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Locale;

/**
 * Компонент автоматической проверки ответов пользователя на учебные карточки.
 *
 * Выполняет нормализацию введённого и эталонного ответов,
 * поддерживает несколько допустимых вариантов ответа и допускает
 * одну опечатку для достаточно длинных слов.
 *
 * При сравнении не учитываются регистр, лишние пробелы,
 * знаки препинания по краям строки и различие между буквами «е» и «ё».
 */
@Component
public class AnswerChecker {

    /**
     * Минимальная длина эталонного ответа, при которой допускается опечатка.
     */
    private static final int TYPO_MIN_LENGTH = 6;

    /**
     * Проверяет соответствие введённого ответа одному из эталонных вариантов.
     *
     * Эталонные варианты разделяются символом «|».
     * Перед сравнением строки нормализуются. Если длина эталонного
     * варианта составляет не менее TYPO_MIN_LENGTH символов,
     * допускается одна опечатка.
     *
     * @param input ответ, введённый пользователем
     * @param expected эталонный ответ, содержащий один или несколько вариантов
     * @return true, если ответ совпадает с одним из вариантов
     * с учётом допустимых правил сравнения, иначе false
     */
    public boolean matches(String input, String expected) {
        if (input == null || expected == null) {
            return false;
        }
        String given = normalize(input);
        if (given.isEmpty()) {
            return false;
        }
        return Arrays.stream(expected.split("\\|"))
                .map(this::normalize)
                .filter(variant -> !variant.isEmpty())
                .anyMatch(variant -> isSame(given, variant));
    }

    /**
     * Сравнивает нормализованный ответ пользователя с эталонным вариантом.
     *
     * Сначала выполняется точное сравнение строк. Если оно неуспешно,
     * проверяется расстояние Левенштейна, но только для вариантов,
     * длина которых не меньше установленного минимального значения.
     *
     * @param given нормализованный ответ пользователя
     * @param variant нормализованный эталонный вариант
     * @return true, если строки совпадают или различаются не более чем
     * одной операцией редактирования при допустимой длине варианта
     */
    private boolean isSame(String given, String variant) {
        if (given.equals(variant)) {
            return true;
        }
        return variant.length() >= TYPO_MIN_LENGTH && levenshtein(given, variant) <= 1;
    }

    /**
     * Нормализует текст перед сравнением.
     *
     * Приводит символы к нижнему регистру, заменяет «ё» на «е»,
     * удаляет пробелы и знаки препинания по краям строки,
     * а последовательности пробелов внутри строки заменяет одним пробелом.
     *
     * @param text исходный текст
     * @return нормализованная строка
     */
    String normalize(String text) {
        String s = text.toLowerCase(Locale.ROOT).replace('ё', 'е').trim();
        s = s.replaceAll("^[\\p{Punct}«»“”\\s]+|[\\p{Punct}«»“”\\s]+$", "");
        return s.replaceAll("\\s+", " ");
    }

    /**
     * Вычисляет расстояние Левенштейна между двумя строками.
     *
     * Расстояние Левенштейна показывает минимальное количество операций
     * вставки, удаления и замены символов, необходимых для преобразования
     * одной строки в другую.
     *
     * Метод использует два массива для хранения промежуточных результатов,
     * что позволяет уменьшить потребление памяти.
     *
     * @param a первая строка
     * @param b вторая строка
     * @return минимальное количество операций редактирования
     */
    static int levenshtein(String a, String b) {
        int[] prev = new int[b.length() + 1];
        int[] cur = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            prev[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] tmp = prev;
            prev = cur;
            cur = tmp;
        }
        return prev[b.length()];
    }
}