package com.ratskey.keyboard;

import android.app.Activity;
import android.os.Bundle;

public final class Tutorial extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        SettingsScreen screen = new SettingsScreen(this, R.string.ime_tutorial, true);
        screen.scrollBody();
        screen.section(R.string.guide_swipes);
        screen.row(getText(R.string.guide_trace), getText(R.string.guide_trace_detail), null, null);
        screen.row(getText(R.string.guide_two), getText(R.string.guide_two_detail), null, null);
        screen.row(getText(R.string.guide_suggest), getText(R.string.guide_suggest_detail), null, null);
        screen.section(R.string.settings_languages);
        screen.row(getText(R.string.km_switch_language), getText(R.string.tip_lang), null, null);
    }
}
