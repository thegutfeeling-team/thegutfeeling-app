package com.example.gutbrainscanner;

import android.content.Context;

import java.util.Calendar;
import java.util.Map;

/**
 * Under-18 mode. It's on if ANY of these is true:
 *  - the birthday entered at sign-up makes the user younger than 18
 *  - the age answered in the survey is under 18
 *  - neither a birthday nor a survey age shows the user is 18 or older
 * In Under-18 mode the user can't share data, the substance-use question is hidden,
 * and alcohol, smoking and substance content is written for teens.
 */
public final class Underage {

    public static final int ADULT_AGE = 18;
    public static final int MIN_AGE = 13;

    private Underage() {
    }

    public static boolean isOn(Context c) {
        Integer birthdayAge = Accounts.age(c);
        Double surveyAge = surveyAge(c);
        if (birthdayAge != null && birthdayAge < ADULT_AGE) return true;
        if (surveyAge != null && surveyAge < ADULT_AGE) return true;
        return birthdayAge == null && surveyAge == null;
    }

    /** Same rule while the survey is being filled in, using the answers typed so far. */
    public static boolean isOn(Context c, Map<String, Object> answersInProgress) {
        Integer birthdayAge = Accounts.age(c);
        Object a = answersInProgress.get("age");
        Double surveyAge = a instanceof Double ? (Double) a : null;
        if (birthdayAge != null && birthdayAge < ADULT_AGE) return true;
        if (surveyAge != null && surveyAge < ADULT_AGE) return true;
        return birthdayAge == null && surveyAge == null;
    }

    static Double surveyAge(Context c) {
        try {
            Object a = GutStore.getAnswers(c, Survey.load(c)).get("age");
            return a instanceof Double ? (Double) a : null;
        } catch (Exception e) {
            return null;
        }
    }

    /** Age in whole years on today's date. */
    public static int ageFrom(int year, int month0, int day) {
        Calendar now = Calendar.getInstance();
        int age = now.get(Calendar.YEAR) - year;
        int m = now.get(Calendar.MONTH), d = now.get(Calendar.DAY_OF_MONTH);
        if (m < month0 || (m == month0 && d < day)) age--;
        return age;
    }
}
