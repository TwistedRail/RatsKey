package com.ratskey.keyboard;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.Keyboard;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.SeekBar;
import java.util.Arrays;
import java.util.Locale;

public final class ThemeColorsActivity extends Activity {
    private static final int[] ROLES = {R.string.theme_color_deck_label, R.string.theme_color_key_label,
            R.string.theme_color_text_label, R.string.theme_color_accent_label, R.string.theme_color_outline_label,
            R.string.theme_color_pressed_label, R.string.theme_color_modifier_label};
    private static final int[] NAMES = {R.string.theme_preset_graphite, R.string.theme_preset_paper, R.string.theme_preset_plum,
            R.string.theme_color_preset_tokyo, R.string.theme_color_preset_hacker, R.string.theme_color_preset_gruvbox,
            R.string.theme_color_preset_emerald};
    // Deck, key, text, accent, outline, pressed key, function key. Attribution is in THEMES.md.
    private static final int[][] PRESETS = {
            {0xff1b1d22, 0xff32353d, 0xfff7f8fb, 0xffa9c7ff, 0xff454952, 0xff475a77, 0xff434650},
            {0xffdedfe4, 0xffffffff, 0xff242632, 0xff455e92, 0xffb9bec9, 0xffbbcee9, 0xffd6dce6},
            {0xff382738, 0xff64475d, 0xffffedf7, 0xffe5a9d0, 0xff86667e, 0xff815777, 0xff513c50},
            {0xff1a1b26, 0xff24283b, 0xffc0caf5, 0xff7aa2f7, 0xff414868, 0xff414868, 0xff292e42},
            {0xff0b0c16, 0xff151828, 0xffddf7ff, 0xff82fb9c, 0xff2d503e, 0xff25523d, 0xff163327},
            {0xff282828, 0xff3c3836, 0xffd4be98, 0xff7daea3, 0xff665c54, 0xff504945, 0xff302e2b},
            {0xff0f2024, 0xff20363a, 0xffe0f3ec, 0xff71e3bc, 0xff385652, 0xff315a51, 0xff1c4641}
    };

    private ThemeProfileStore profiles;
    private String profileId;
    private SettingsScreen screen;
    private Preview preview;
    private TouchColorPicker picker;
    private int[] draft;
    private final ThemeGradient[] gradients = new ThemeGradient[3];
    private int editingStop = -1;
    private int previewMode;
    private int editing;
    private TextView presetValue;
    private Button exact;
    private View roleSwatch;
    private EditText hexDialog;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        profiles = new ThemeProfileStore(this);
        profileId = getIntent().getStringExtra(ThemeProfileStore.EXTRA_PROFILE);
        if (profileId == null || !profiles.ids().contains(profileId)) { finish(); return; }
        loadPalette(profiles.palette(profileId));
        if (state != null) {
            int[] restored = state.getIntArray("draft");
            if (restored != null) System.arraycopy(restored, 0, draft, 0, Math.min(restored.length, draft.length));
            String[] savedGradients = state.getStringArray("gradients");
            if (savedGradients != null && savedGradients.length==3) {
                for(int i=0;i<3;i++) gradients[i]=ThemeGradient.decode(savedGradients[i],draft[i==2?6:i]);
            }
            editingStop=state.getInt("editingStop",-1);
            previewMode=state.getInt("previewMode",0);
            editing = Math.max(-1, Math.min(ROLES.length - 1, state.getInt("editing")));
        }
        screen = new SettingsScreen(this, R.string.theme_colors_title, true);
        preview = new Preview(this);
        preview.setId(R.id.theme_color_preview);
        preview.setContentDescription(getString(R.string.theme_color_preview_label));
        screen.root.addView(preview, new LinearLayout.LayoutParams(-1, screen.dp(140)));
        screen.root.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            int available = b - t - v.getPaddingTop() - v.getPaddingBottom();
            int height = Math.max(1, Math.min(screen.dp(248), Math.round(available * .32f)));
            if (preview.getLayoutParams().height != height) {
                preview.getLayoutParams().height = height;
                preview.post(preview::requestLayout);
            }
        });
        LinearLayout previewModes = new LinearLayout(this);
        String[] modes = {"Keyboard", "Picker", "Search", "Punctuation"};
        for (int i=0;i<modes.length;i++) {
            final int index=i;
            TextView tab=screen.text(modes[i],12,SettingsScreen.ACCENT); tab.setGravity(Gravity.CENTER);
            tab.setContentDescription(modes[i]+" preview"); tab.setFocusable(true);
            tab.setOnClickListener(v -> {previewMode=index; preview.setMode(index);});
            previewModes.addView(tab,new LinearLayout.LayoutParams(0,screen.dp(40),1));
        }
        screen.root.addView(previewModes);
        preview.setMode(previewMode);
        screen.scrollBody();
        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        actions.setPadding(screen.dp(12), screen.dp(4), screen.dp(12), screen.dp(4));
        Button cancel = button(getText(android.R.string.cancel), SettingsScreen.PAGE);
        cancel.setOnClickListener(v -> finish());
        actions.addView(cancel);
        Button save = button(getText(R.string.theme_color_save_label), SettingsScreen.ACCENT);
        save.setTextColor(SettingsScreen.PAGE);
        save.setId(R.id.theme_color_save);
        save.setOnClickListener(v -> {
            profiles.save(profileId, palette());
            finish();
        });
        actions.addView(save);
        screen.root.addView(actions);
        render();
        if (state != null && picker!=null) {
            picker.restore(state.getFloatArray("hsv"));
            if (state.containsKey("hexDialog")) showExact(state.getString("hexDialog"));
        }
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (draft==null) return;
        state.putIntArray("draft", draft);
        state.putStringArray("gradients", new String[]{gradients[0].encode(),gradients[1].encode(),gradients[2].encode()});
        state.putInt("editingStop",editingStop); state.putInt("previewMode",previewMode);
        state.putInt("editing", editing);
        if(picker!=null) state.putFloatArray("hsv", picker.values());
        if (hexDialog != null) state.putString("hexDialog", hexDialog.getText().toString());
    }

    private KeyboardPalette palette() {
        return new KeyboardPalette(draft[0], draft[1], draft[2], draft[3], draft[4], draft[5], draft[6],gradients[0],gradients[1],gradients[2]);
    }

    private void loadPalette(KeyboardPalette p) {
        draft=p.colors(); gradients[0]=p.deckGradient; gradients[1]=p.keyGradient; gradients[2]=p.modifierGradient; editingStop=-1;
    }
    private int surfaceIndex() { return editing==0?0:editing==1?1:editing==6?2:-1; }
    private ThemeGradient gradient() { return gradients[surfaceIndex()]; }
    private void setGradient(ThemeGradient value) { gradients[surfaceIndex()]=value; updatePreview(); }
    private int currentColor() { return editingStop>=0 && surfaceIndex()>=0 ? gradient().colors[editingStop]:draft[editing]; }
    private void writeColor(int color) {
        if (editingStop>=0 && surfaceIndex()>=0) gradients[surfaceIndex()]=gradient().color(editingStop,color);
        else {
            draft[editing]=color;
            if(surfaceIndex()>=0 && gradient().mode==ThemeGradient.SOLID) gradients[surfaceIndex()]=ThemeGradient.solid(color);
        }
    }

    private int presetIndex() {
        for(ThemeGradient g:gradients) if(g.mode!=ThemeGradient.SOLID) return -1;
        for (int i = 0; i < PRESETS.length; i++) if (Arrays.equals(draft, PRESETS[i])) return i;
        return -1;
    }

    private Button button(CharSequence label, int surface) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setText(label);
        b.setMinHeight(screen.dp(48));
        b.setStateListAnimator(null);
        b.setTextColor(SettingsScreen.ACCENT);
        b.setBackground(screen.buttonSurface(surface, 16));
        b.setPadding(screen.dp(16), 0, screen.dp(16), 0);
        return b;
    }

    private void render() {
        screen.body.removeAllViews();
        picker=null;roleSwatch=null;exact=null;
        screen.section(0);
        presetValue = screen.text("", 16, SettingsScreen.ACCENT);
        screen.row(getText(R.string.theme_color_presets), null, withChevron(presetValue),
                () -> choose(true)).setId(R.id.theme_color_preset);
        screen.row("Reset to original", "Restore the profile’s original colors", null, () -> {
            new AlertDialog.Builder(this).setTitle("Reset profile?").setPositiveButton("Reset", (d, w) -> {
                loadPalette(profiles.original(profileId)); render();
            }).setNegativeButton(android.R.string.cancel, null).show();
        });
        renderRoleGroup(R.string.theme_group_background,0);
        renderRoleGroup(R.string.theme_group_keys,1);
        renderRoleGroup(R.string.theme_group_special,6);
        renderRoleGroup(R.string.theme_group_text,2,3);
        renderRoleGroup(R.string.theme_group_feedback,4,5);
        updatePreview();
    }

    private void renderRoleGroup(int title,int... roles) {
        screen.section(title);
        for(int role:roles) {roleRow(role);if(editing==role) renderRoleEditor();}
    }
    private void renderRoleEditor() {
        if (surfaceIndex()>=0) renderGradientControls();
        roleSwatch = new View(this);
        roleSwatch.setLayoutParams(new LinearLayout.LayoutParams(screen.dp(36), screen.dp(28)));
        GradientDrawable chip = screen.shape(currentColor(), 8);
        chip.setStroke(screen.dp(1), SettingsScreen.SECONDARY);
        roleSwatch.setBackground(chip);
        roleSwatch.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        screen.row(getText(ROLES[editing]), editingStop>=0 ? "Gradient stop "+(editingStop+1) : "Base color", withChevron(roleSwatch), () -> choose(false)).setId(R.id.theme_color_role);
        picker = new TouchColorPicker(screen, currentColor(), color -> {
            int alpha = editingStop>=0 ? currentColor() & 0xff000000 : 0xff000000;
            writeColor(alpha | (color & 0xffffff));
            updatePreview();
        });
        screen.addToGroup(picker);
        exact = button("", SettingsScreen.SURFACE);
        exact.setId(R.id.theme_color_exact);
        exact.setOnClickListener(v -> showExact(format(currentColor())));
        screen.addToGroup(exact);
        if(editingStop>=0 && surfaceIndex()>=0) slider("Stop opacity",0,100,Math.round((currentColor()>>>24)*100f/255f), value -> {
            writeColor((Math.round(value*255f/100f)<<24)|(currentColor()&0xffffff)); updatePreview();
        });
        updatePreview();
    }

    private void roleRow(int role) {
        View dot=new View(this); dot.setLayoutParams(new LinearLayout.LayoutParams(screen.dp(28),screen.dp(24)));
        dot.setBackground(screen.shape(draft[role],6));
        screen.row(getText(ROLES[role]), editing==role ? "Editing" : null,dot,()->{editing=editing==role?-1:role;editingStop=-1;render();});
    }
    private void renderGradientControls() {
        ThemeGradient g=gradient(); String[] types={"Solid","Linear","Radial"};
        screen.row("Fill type",types[g.mode],null,()->new AlertDialog.Builder(this).setTitle("Fill type")
                .setSingleChoiceItems(types,g.mode,(d,i)->{ d.dismiss(); ThemeGradient changed=g.mode(i);
                    if(i!=ThemeGradient.SOLID && g.mode==ThemeGradient.SOLID && g.colors[0]==g.colors[1]) {
                        changed=changed.color(0,draft[editing]).color(1,KeyboardPalette.blend(draft[editing],0xffffffff,.35f));
                    }
                    gradients[surfaceIndex()]=changed; editingStop=-1; render();
                }).setNegativeButton(android.R.string.cancel,null).show());
        if(g.mode==ThemeGradient.SOLID) { editingStop=-1; return; }
        if(editing!=0) screen.row("Gradient scope",g.continuous?(editing==1?"Across all key faces":"Across keyboard"):"Individual keys",null,()->{
            gradients[surfaceIndex()]=gradient().continuous(!gradient().continuous); render();
        });
        if(g.mode==ThemeGradient.LINEAR) slider("Angle",0,359,g.angle,v->setGradient(gradient().geometry(v,gradient().centerX,gradient().centerY,gradient().radius)));
        else {
            slider("Center X (%)",0,100,g.centerX,v->setGradient(gradient().geometry(gradient().angle,v,gradient().centerY,gradient().radius)));
            slider("Center Y (%)",0,100,g.centerY,v->setGradient(gradient().geometry(gradient().angle,gradient().centerX,v,gradient().radius)));
            slider("Radius (%)",10,150,g.radius,v->setGradient(gradient().geometry(gradient().angle,gradient().centerX,gradient().centerY,v)));
        }
        screen.row("Base color",editingStop<0?"Editing":"Underlying color",null,()->{editingStop=-1;render();});
        for(int i=0;i<g.colors.length;i++) {
            final int stop=i; View swatch=new View(this); swatch.setLayoutParams(new LinearLayout.LayoutParams(screen.dp(32),screen.dp(24)));
            swatch.setBackground(screen.shape(g.colors[i],6));
            screen.row("Stop "+(i+1),g.positions[i]+"%"+(editingStop==i?" · Editing":""),swatch,()->{editingStop=stop;render();});
        }
        if(editingStop>0 && editingStop<g.colors.length-1) slider("Stop position (%)",g.positions[editingStop-1],g.positions[editingStop+1],g.positions[editingStop], v->setGradient(gradient().position(editingStop,v)));
        if(g.colors.length<12) screen.row("+ Add color stop",null,null,()->{gradients[surfaceIndex()]=gradient().add();editingStop=gradient().colors.length-2;render();});
        if(g.colors.length>2 && editingStop>=0) screen.row("Remove selected stop",null,null,()->{gradients[surfaceIndex()]=gradient().remove(editingStop);editingStop=-1;render();});
        screen.row("Reverse colors",null,null,()->{gradients[surfaceIndex()]=gradient().reverse();editingStop=-1;render();});
    }
    private interface SliderAction {void change(int value);}
    private void slider(String label,int min,int max,int current,SliderAction action) {
        LinearLayout column=screen.column(); column.setPadding(screen.dp(16),screen.dp(6),screen.dp(16),screen.dp(6));
        TextView title=screen.text(label+" · "+current,14,SettingsScreen.INK); column.addView(title);
        SeekBar bar=new SeekBar(this); bar.setMax(max-min); bar.setProgress(current-min); bar.setContentDescription(label);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int progress,boolean user){if(user){title.setText(label+" · "+(min+progress));action.change(min+progress);}}
            public void onStartTrackingTouch(SeekBar b){} public void onStopTrackingTouch(SeekBar b){}
        }); column.addView(bar);screen.addToGroup(column);
    }

    private View withChevron(View value) {
        LinearLayout trailing = new LinearLayout(this);
        trailing.setGravity(Gravity.CENTER_VERTICAL);
        trailing.addView(value);
        TextView arrow = screen.text("▾", 16, SettingsScreen.SECONDARY);
        arrow.setPaddingRelative(screen.dp(8), 0, screen.dp(4), 0);
        arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        trailing.addView(arrow);
        return trailing;
    }

    private String format(int color) {
        return editingStop>=0 ? String.format(Locale.ROOT,"#%08X",color) : String.format(Locale.ROOT,"#%06X",color & 0xffffff);
    }

    private void updatePreview() {
        if(preview!=null) preview.setPalette(palette());
        if(presetValue==null)return;
        int selected = presetIndex();
        presetValue.setText(selected < 0 ? R.string.theme_color_custom : NAMES[selected]);
        if(roleSwatch==null || exact==null || editing<0)return;
        ((GradientDrawable) roleSwatch.getBackground()).setColor(currentColor());
        exact.setText(getString(R.string.theme_color_hex_label) + "   " + format(currentColor()));
    }

    private void choose(boolean preset) {
        int[] ids = preset ? NAMES : ROLES;
        String[] options = new String[ids.length];
        for (int i = 0; i < options.length; i++) options[i] = getString(ids[i]);
        new AlertDialog.Builder(this).setTitle(preset ? R.string.theme_color_presets : R.string.theme_color_role)
                .setSingleChoiceItems(options, preset ? presetIndex() : editing, (d, i) -> {
                    d.dismiss();
                    if (preset) { int[] c=PRESETS[i]; loadPalette(new KeyboardPalette(c[0],c[1],c[2],c[3],c[4],c[5],c[6])); }
                    else { editing = i; editingStop=-1; }
                    render();
                }).setNegativeButton(android.R.string.cancel, null).show();
    }

    private void showExact(String value) {
        LinearLayout box = screen.column();
        box.setPadding(screen.dp(20), 0, screen.dp(20), 0);
        EditText field = new EditText(this);
        hexDialog = field;
        field.setId(R.id.theme_color_hex);
        field.setContentDescription(getText(R.string.theme_color_hex_label));
        field.setSingleLine();
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        field.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        field.setSelectAllOnFocus(true);
        field.setText(value);
        box.addView(field);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(R.string.theme_color_hex_label).setView(box)
                .setPositiveButton(android.R.string.ok, null).setNegativeButton(android.R.string.cancel, null).create();
        dialog.setOnDismissListener(d -> hexDialog = null);
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String input = field.getText().toString().trim();
            if (!input.matches(editingStop>=0 ? "#?(?:[a-fA-F0-9]{6}|[a-fA-F0-9]{8})" : "#?[a-fA-F0-9]{6}")) {
                field.setError(getText(R.string.theme_color_hex_error));
                return;
            }
            writeColor(Color.parseColor(input.startsWith("#") ? input : "#" + input));
            picker.setColor(currentColor());
            updatePreview();
            dialog.dismiss();
        });
        field.setOnEditorActionListener((v, action, e) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            return true;
        });
    }

    private static final class Preview extends View {
        private final Keyboard keyboard;
        private final PaletteKeyPainter painter;
        private final Drawable[] tools = new Drawable[3];
        private final int toolsHeight;
        private KeyboardPalette palette;
        private int mode;
        void setMode(int value){mode=value;invalidate();}
        Preview(Context c) {
            super(c);
            try {
                KeyboardConfig language = KeyboardConfig.getKeyboard(c, KeyboardConfig.getCurrentKeyboard(c));
                LayoutConfig layout = LayoutConfig.getLayout(c, LayoutConfig.getCurrentLayout(c));
                int keys = language.latin && layout.layout > 0 ? layout.layout : language.qwerty;
                keyboard = new LatinKeyboard(c, keys);
            } catch (java.io.IOException | org.xmlpull.v1.XmlPullParserException e) {
                throw new IllegalStateException("Invalid keyboard layout resource", e);
            }
            toolsHeight = Math.round(36 * getResources().getDisplayMetrics().density);
            int[] icons = {R.drawable.km_tools_emoji, R.drawable.km_tools_copy, R.drawable.km_tools_paste};
            for (int i = 0; i < icons.length; i++) tools[i] = c.getDrawable(icons[i]).mutate();
            keyboard.setShifted(true);
            painter = new PaletteKeyPainter(c);
        }

        void setPalette(KeyboardPalette palette) {
            this.palette = palette;
            for (Drawable icon : tools) icon.setTint(palette.accent);
            setBackground(GradientPaint.background(palette.deck,palette.deckGradient));
            invalidate();
        }

        @Override protected void onDraw(Canvas c) {
            if (palette == null) return;
            if(mode==1) {drawPicker(c);return;}
            int w = keyboard.getMinWidth(), h = keyboard.getHeight() + toolsHeight;
            if (w <= 0 || h <= 0) return;
            float scale = Math.min((float) getWidth() / w, (float) getHeight() / h);
            c.save();
            c.translate((getWidth() - w * scale) / 2, (getHeight() - h * scale) / 2);
            c.scale(scale, scale);
            if(mode==2) drawSearchToolbar(c,w);
            else for (int i = 0; i < tools.length; i++) {
                Drawable icon = tools[i];
                int left = w * (2 * i + 1) / 6 - icon.getIntrinsicWidth() / 2;
                int top = (toolsHeight - icon.getIntrinsicHeight()) / 2;
                icon.setBounds(left, top, left + icon.getIntrinsicWidth(), top + icon.getIntrinsicHeight());
                icon.draw(c);
            }
            c.translate(0, toolsHeight);
            c.clipRect(0, 0, w, keyboard.getHeight());
            painter.draw(c, keyboard, palette);
            ArabicAlternates.drawHints(c, keyboard, palette.text, getResources().getDisplayMetrics().density);
            if(mode==3) drawPunctuation(c,w,keyboard.getHeight());
            c.restore();
        }
        private void drawSearchToolbar(Canvas c,int w){
            android.graphics.Paint p=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            p.setColor(palette.accent);p.setTextAlign(android.graphics.Paint.Align.CENTER);p.setTextSize(toolsHeight*.45f);
            c.drawText("⌨   heart     ♥    ♡    ❣    ❤",w/2f,toolsHeight*.67f,p);
        }
        private void drawPicker(Canvas c){
            android.graphics.Paint p=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            float w=getWidth(),h=getHeight(),bar=h*.24f;
            p.setColor(palette.modifier);c.drawRect(0,0,w,bar,p);
            p.setColor(palette.accent);p.setTextSize(bar*.47f);p.setTextAlign(android.graphics.Paint.Align.CENTER);
            c.drawText(mode==1?"⌨   Emoji     Unicode":"⌨   heart     ♥  ❣  ❤",w/2,bar*.68f,p);
            String[] cells=mode==1?new String[]{"😀","😎","👍","💑","🌈","🎉","🐱","🍎","⭐","♥","🎵","🌙"}:new String[]{"♥","♡","❣","❤","❥","❦","❧","⚝","✦","✧","⋆","★"};
            for(int i=0;i<cells.length;i++){float x=(i%6+.5f)*w/6,y=bar+(i/6+.55f)*(h-bar)/2;p.setColor(palette.key);c.drawRoundRect(x-w/13,y-(h-bar)/6,x+w/13,y+(h-bar)/6,8,8,p);p.setColor(palette.text);p.setTextSize((h-bar)/4);c.drawText(cells[i],x,y-(p.ascent()+p.descent())/2,p);}
        }
        private void drawPunctuation(Canvas c,int w,int h){
            android.graphics.Paint p=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);p.setTextAlign(android.graphics.Paint.Align.CENTER);
            float radius=Math.min(w,h)*.18f,cx=w*.72f,cy=h*.72f,cell=radius*.32f;String[] marks={",","'","?","\"","!","."};
            for(int i=0;i<marks.length;i++){double a=Math.PI+i*Math.PI/4;float x=i==5?cx:cx+radius*(float)Math.cos(a),y=i==5?cy:cy+radius*(float)Math.sin(a);p.setColor(i==2?palette.pressed:palette.modifier);c.drawCircle(x,y,cell,p);p.setColor(palette.text);p.setTextSize(cell*1.3f);c.drawText(marks[i],x,y-(p.ascent()+p.descent())/2,p);}
        }
    }
}
