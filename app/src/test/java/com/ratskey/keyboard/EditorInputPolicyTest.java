package com.ratskey.keyboard;

import android.text.InputType;
import android.view.inputmethod.EditorInfo;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class EditorInputPolicyTest {
    @Test public void detectsEveryTextPasswordVariationWithOrWithoutFlags() {
        int[] variations = {
                InputType.TYPE_TEXT_VARIATION_PASSWORD,
                InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
                InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
        };
        for (int variation : variations) {
            int type = InputType.TYPE_CLASS_TEXT | variation;
            assertTrue(EditorInputPolicy.isPassword(type));
            assertTrue(EditorInputPolicy.isPassword(type | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                    | InputType.TYPE_TEXT_FLAG_AUTO_CORRECT));
        }
    }

    @Test public void detectsNumericPasswordOnlyForNumberClass() {
        assertTrue(EditorInputPolicy.isPassword(InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_VARIATION_PASSWORD));
        assertFalse(EditorInputPolicy.isPassword(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_URI));
        assertFalse(EditorInputPolicy.isPassword(InputType.TYPE_CLASS_NUMBER));
        assertFalse(EditorInputPolicy.isPassword(InputType.TYPE_CLASS_PHONE));
    }

    @Test public void ordinaryTextRemainsOutsidePasswordMode() {
        assertFalse(EditorInputPolicy.isPassword(InputType.TYPE_CLASS_TEXT));
        assertFalse(EditorInputPolicy.isPassword(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS));
        assertFalse(EditorInputPolicy.isPassword(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS));
        assertFalse(EditorInputPolicy.isPassword(InputType.TYPE_NULL));
    }

    @Test public void noPersonalizedLearningIsIndependentOfPasswordClassification() {
        assertTrue(EditorInputPolicy.allowsLearning(EditorInfo.IME_ACTION_DONE));
        assertFalse(EditorInputPolicy.allowsLearning(EditorInfo.IME_ACTION_DONE
                | EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING));
    }
}
