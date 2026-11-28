"""Differential test of the real chat wrapper against its pre-optimization implementation.

The small stubs isolate the wrapper from the browser/game runtime. Java is optional;
the repository's bundled ECJ compiles the test when a runtime is present.
"""
from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'sources/main/java/net/minecraft/client/gui/GuiUtilRenderComponents.java'
ORIGINAL = ROOT / 'tests/fixtures/chatwrap/OriginalGuiUtilRenderComponents.java'
HARNESS = ROOT / 'tests/fixtures/chatwrap/ChatWrapCheck.java'

STUBS = {
    'com/google/common/collect/Lists.java': '''package com.google.common.collect;
import java.util.ArrayList;
public class Lists {
  public static <T> ArrayList<T> newArrayList() { return new ArrayList<T>(); }
  public static <T> ArrayList<T> newArrayList(Iterable<? extends T> it) {
    ArrayList<T> a = new ArrayList<T>(); for (T v : it) a.add(v); return a;
  }
}''',
    'net/minecraft/client/Minecraft.java': '''package net.minecraft.client;
public class Minecraft {
  private static final Minecraft INSTANCE = new Minecraft();
  public Settings gameSettings = new Settings();
  public static Minecraft getMinecraft() { return INSTANCE; }
  public static class Settings { public boolean chatColours = true; }
}''',
    'net/minecraft/util/EnumChatFormatting.java': '''package net.minecraft.util;
public class EnumChatFormatting {
  public static String getTextWithoutFormattingCodes(String s) {
    return s.replaceAll("(?i)\\u00a7[0-9a-fk-or]", "");
  }
}''',
    'net/minecraft/util/ChatStyle.java': '''package net.minecraft.util;
public class ChatStyle {
  public final String code; public final int id;
  public ChatStyle(String code, int id) { this.code = code; this.id = id; }
  public String getFormattingCode() { return code; }
  public ChatStyle createShallowCopy() { return new ChatStyle(code, id); }
}''',
    'net/minecraft/util/IChatComponent.java': '''package net.minecraft.util;
public interface IChatComponent extends Iterable<IChatComponent> {
  String getUnformattedTextForChat(); ChatStyle getChatStyle();
  IChatComponent setChatStyle(ChatStyle s); IChatComponent appendSibling(IChatComponent s);
}''',
    'net/minecraft/util/ChatComponentText.java': '''package net.minecraft.util;
import java.util.*;
public class ChatComponentText implements IChatComponent {
  public final String text; public ChatStyle style = new ChatStyle("", 0);
  public final List<IChatComponent> siblings = new ArrayList<IChatComponent>();
  public ChatComponentText(String text) { this.text = text; }
  public String getUnformattedTextForChat() { return text; }
  public ChatStyle getChatStyle() { return style; }
  public IChatComponent setChatStyle(ChatStyle s) { style = s; return this; }
  public IChatComponent appendSibling(IChatComponent s) { siblings.add(s); return this; }
  public Iterator<IChatComponent> iterator() {
    List<IChatComponent> l = new ArrayList<IChatComponent>(); l.add(this); l.addAll(siblings); return l.iterator();
  }
}''',
    'net/minecraft/client/gui/FontRenderer.java': '''package net.minecraft.client.gui;
public class FontRenderer {
  public int getStringWidth(String s) {
    int n = 0; for (int i = 0; i < s.length(); i++) {
      if (s.charAt(i) == '\\u00a7' && i + 1 < s.length()) { i++; continue; }
      n += s.charAt(i) == 'W' ? 2 : 1;
    } return n;
  }
  public String trimStringToWidth(String s, int width, boolean reverse) {
    int n = 0, i = 0; while (i < s.length()) {
      if (s.charAt(i) == '\\u00a7' && i + 1 < s.length()) { i += 2; continue; }
      int w = s.charAt(i) == 'W' ? 2 : 1;
      if (n + w > width) break; n += w; i++;
    } return s.substring(0, i);
  }
}''',
}


def compile_harness(directory):
    files = []
    for name, content in STUBS.items():
        path = Path(directory) / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(content, encoding='utf-8')
        files.append(str(path))
    subprocess.run(['java', '-cp', str(ROOT / 'buildtools/deps/eclipse-formatter.jar'),
                    'org.eclipse.jdt.internal.compiler.batch.Main', '-proc:none', '-source', '1.8', '-target', '1.8',
                    '-nowarn', '-encoding', 'UTF-8', '-d', directory, *files,
                    str(JAVA), str(ORIGINAL), str(HARNESS)], check=True, capture_output=True, text=True)


@unittest.skipUnless(shutil.which('java'), 'requires Java')
class ChatWrapQueueTest(unittest.TestCase):
    def test_original_and_optimized_match(self):
        with tempfile.TemporaryDirectory() as directory:
            compile_harness(directory)
            result = subprocess.run(['java', '-cp', directory, 'ChatWrapCheck'],
                                    check=True, capture_output=True, text=True, timeout=60)
            self.assertIn('OK', result.stdout)


if __name__ == '__main__':
    unittest.main()
