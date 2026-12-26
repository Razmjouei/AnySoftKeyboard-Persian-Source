package com.anysoftkeyboard.keyboards;

import android.content.Context;
import com.anysoftkeyboard.keyboards.Keyboard.Key;
import com.menny.android.anysoftkeyboard.AnyApplication;
import java.util.ArrayList;
import java.util.List;

/** Local changes: Persian digits and symbols, and the row of language buttons. */
public final class PersianMod {
  /** Key code of the first language button. The next ones count down from here. */
  public static final int LANGUAGE_KEY_BASE = -2000;

  private static final int MAX_LANGUAGES = 20;

  /** True while the last used alphabet keyboard is Persian. Read by the symbols keyboards. */
  static boolean sPersianActive = false;

  private PersianMod() {}

  public static boolean isLanguageKey(int code) {
    return code <= LANGUAGE_KEY_BASE && code > LANGUAGE_KEY_BASE - MAX_LANGUAGES;
  }

  private static String mirror(String s) {
    final String from = "()[]{}<>\u00ab\u00bb";
    final String to = ")(][}{><\u00bb\u00ab";
    final int i = s.length() == 1 ? from.indexOf(s.charAt(0)) : -1;
    return i < 0 ? s : String.valueOf(to.charAt(i));
  }

  private static int persianCode(int code, boolean digits) {
    if (digits && code >= '0' && code <= '9') return 0x06F0 + code - '0';
    switch (code) {
      case '%':
        return 0x066A;
      case ',':
        return 0x060C;
      case ';':
        return 0x061B;
      case '?':
        return 0x061F;
      default:
        return code;
    }
  }

  private static String fraction(int code) {
    final String all = "\u00bd\u2153\u2154\u00bc\u00be\u215b\u215c\u215d\u215e";
    final String[] values = {
      "\u06f1/\u06f2", "\u06f1/\u06f3", "\u06f2/\u06f3", "\u06f1/\u06f4", "\u06f3/\u06f4",
      "\u06f1/\u06f8", "\u06f3/\u06f8", "\u06f5/\u06f8", "\u06f7/\u06f8"
    };
    final int i = all.indexOf(code);
    return i < 0 ? null : values[i];
  }

  static void localize(List<Key> keys, boolean digits) {
    for (Key key : keys) {
      if (key.getCodesCount() != 1) continue;
      final int original = key.getPrimaryCode();
      if (original <= 0) continue;
      final boolean digitKey = digits && original >= '0' && original <= '9';
      final int code = persianCode(original, digits);
      if (code != original) {
        key.mCodes = new int[] {code};
        key.label = new String(Character.toChars(code));
      } else if (key.label != null) {
        key.label = mirror(key.label.toString());
      }
      if (key instanceof AnyKeyboard.AnyKey anyKey
          && anyKey.mShiftedCodes != null
          && anyKey.mShiftedCodes.length == 1) {
        anyKey.mShiftedCodes = new int[] {persianCode(anyKey.mShiftedCodes[0], digits)};
      }
      if (key.popupCharacters != null && key.popupCharacters.length() > 0) {
        final List<String> texts = new ArrayList<>();
        key.popupCharacters
            .toString()
            .codePoints()
            .forEach(
                c -> {
                  final String f = fraction(c);
                  texts.add(
                      f != null ? f : new String(Character.toChars(persianCode(c, digits))));
                });
        // the English digit stays reachable
        if (digitKey) texts.add(String.valueOf((char) original));
        key.popupTexts = texts.toArray(new String[0]);
      }
    }
  }

  /** Builds the long-press keyboard for a key with localized popups. */
  public static void applyPopupTexts(AnyPopupKeyboard popup, String[] texts) {
    for (Key key : popup.getKeys()) {
      final int index = key.getPrimaryCode() - 0xE000;
      if (index < 0 || index >= texts.length) continue;
      final String text = texts[index];
      key.label = mirror(text);
      if (text.codePointCount(0, text.length()) == 1) {
        key.mCodes = new int[] {text.codePointAt(0)};
        setShiftedCodes(key, key.mCodes);
      } else {
        key.mCodes = new int[0];
        setShiftedCodes(key, new int[0]);
        key.text = text;
      }
    }
  }

  private static void setShiftedCodes(Key key, int[] codes) {
    if (key instanceof AnyKeyboard.AnyKey anyKey) {
      anyKey.mShiftedCodes = codes;
    }
  }

  public static String placeholders(int count) {
    final StringBuilder builder = new StringBuilder();
    for (int i = 0; i < Math.min(count, 15); i++) builder.append((char) (0xE000 + i));
    return builder.toString();
  }

  private static String shortName(String locale) {
    if (locale == null) return "?";
    if (locale.startsWith("fa")) return "\u0641\u0627";
    if (locale.startsWith("en")) return "EN";
    if (locale.startsWith("el")) return "\u0395\u039b";
    return locale.toUpperCase(java.util.Locale.ROOT);
  }

  static List<String> languageLabels(Context context) {
    final List<String> labels = new ArrayList<>();
    for (KeyboardAddOnAndBuilder builder :
        AnyApplication.getKeyboardFactory(context).getEnabledAddOns()) {
      if (labels.size() == MAX_LANGUAGES) break;
      labels.add(shortName(builder.getKeyboardLocale()));
    }
    return labels;
  }

  /** The id of the enabled keyboard behind a language button, or null. */
  public static String keyboardIdForKey(Context context, int code) {
    final List<KeyboardAddOnAndBuilder> builders =
        AnyApplication.getKeyboardFactory(context).getEnabledAddOns();
    final int index = LANGUAGE_KEY_BASE - code;
    return index < builders.size() ? builders.get(index).getId().toString() : null;
  }
}
