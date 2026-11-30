package com.ratskey.keyboard;

import android.content.SharedPreferences;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;

public class ThemeProfileStoreTest {
    private final KeyboardPalette original = new KeyboardPalette(1,2,3,4,5,6,7);
    private final KeyboardPalette edited = new KeyboardPalette(11,12,13,14,15,16,17,
            ThemeGradient.solid(11).mode(ThemeGradient.LINEAR).color(1,42), ThemeGradient.solid(12), ThemeGradient.solid(17));

    @Test public void migrationPreservesLegacyPaletteAndActiveSelection() {
        SharedPreferences p=memory(); SharedPreferences.Editor e=p.edit();
        original.write(e,""); e.putString(ThemeConfig.PREFERENCES_CURRENT_THEME,KeyboardPalette.CUSTOM).apply();
        ThemeProfileStore store=new ThemeProfileStore(p,edited);
        assertEquals(3,store.ids().size()); assertEquals(store.ids().get(0),store.activeId());
        assertTrue(original.sameColors(store.palette(store.activeId())));
        assertEquals(store.ids(),new ThemeProfileStore(p,edited).ids());
    }
    @Test public void editingInactiveProfileNeverChangesActiveProfileAndDeletionFallsBack() {
        SharedPreferences p=memory(); ThemeProfileStore store=new ThemeProfileStore(p,original);
        String first=store.ids().get(0),second=store.ids().get(1);
        store.activate(first); store.save(second,edited);
        assertTrue(original.sameColors(KeyboardPalette.read(p,"",original)));
        assertTrue(edited.sameColors(store.palette(second)));
        store.activate(second);
        assertTrue(edited.sameColors(KeyboardPalette.read(p,"",original)));
        store.delete(second); assertEquals("",store.activeId());
        assertEquals("theme_graphite",p.getString(ThemeConfig.PREFERENCES_CURRENT_THEME,""));
        assertFalse(store.ids().contains(second));
    }
    @Test public void duplicateRenameResetBaselineAndReloadStayIndependent() {
        SharedPreferences p=memory(); ThemeProfileStore store=new ThemeProfileStore(p,original);
        String id=store.create("Gradient",edited),copy=store.duplicate(id);
        store.rename(copy,"Copy"); store.save(copy,original);
        assertTrue(edited.sameColors(store.palette(id))); assertTrue(edited.sameColors(store.original(copy)));
        ThemeProfileStore reload=new ThemeProfileStore(p,original);
        assertEquals("Copy",reload.name(copy)); assertTrue(original.sameColors(reload.palette(copy)));
        assertTrue(edited.sameColors(reload.palette(id)));
    }

    /** Minimal Android-interface double: tests storage behavior without framework methods or device. */
    private static SharedPreferences memory() {
        Map<String,Object> map=new HashMap<>();
        return (SharedPreferences)Proxy.newProxyInstance(SharedPreferences.class.getClassLoader(),new Class[]{SharedPreferences.class},(proxy,method,args)->{
            switch(method.getName()) {
                case "contains": return map.containsKey(args[0]);
                case "getAll": return new HashMap<>(map);
                case "getString": case "getInt": case "getBoolean": case "getFloat": case "getLong": case "getStringSet":
                    return map.containsKey(args[0])?map.get(args[0]):args[1];
                case "edit":
                    Map<String,Object> changes=new HashMap<>();
                    return Proxy.newProxyInstance(SharedPreferences.Editor.class.getClassLoader(),new Class[]{SharedPreferences.Editor.class},(editor,m,a)->{
                        String name=m.getName();
                        if(name.startsWith("put")){changes.put((String)a[0],a[1]);return editor;}
                        if(name.equals("remove")){changes.put((String)a[0],null);return editor;}
                        if(name.equals("apply")||name.equals("commit")){for(Map.Entry<String,Object> c:changes.entrySet())if(c.getValue()==null)map.remove(c.getKey());else map.put(c.getKey(),c.getValue());return name.equals("commit")?true:null;}
                        throw new UnsupportedOperationException(name);
                    });
                default:throw new UnsupportedOperationException(method.getName());
            }
        });
    }
}
