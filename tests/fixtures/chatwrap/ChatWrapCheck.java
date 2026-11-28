import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiUtilRenderComponents;
import net.minecraft.client.gui.OriginalGuiUtilRenderComponents;
import net.minecraft.util.*;

public class ChatWrapCheck {
    private static final FontRenderer FONT = new FontRenderer();
    private static volatile int sink;

    private static String snapshot(List<IChatComponent> lines) {
        StringBuilder out = new StringBuilder();
        for (IChatComponent line : lines) {
            ChatComponentText l = (ChatComponentText) line;
            out.append("[");
            for (IChatComponent part : l.siblings) {
                ChatComponentText p = (ChatComponentText) part;
                out.append(p.text.length()).append(':').append(p.text).append('/');
                out.append(p.style.id).append(':').append(p.style.code).append(';');
            }
            out.append("]");
        }
        return out.toString();
    }

    private static void compare(ChatComponentText input, int width, boolean spaces, boolean forceColors) {
        String old = snapshot(OriginalGuiUtilRenderComponents.func_178908_a(input, width, FONT, spaces, forceColors));
        String now = snapshot(GuiUtilRenderComponents.func_178908_a(input, width, FONT, spaces, forceColors));
        if (!old.equals(now)) throw new AssertionError("Mismatch width=" + width + "\n" + old + "\n" + now);
    }

    private static ChatComponentText input(int count, Random r) {
        String[] texts = {"", "a", "hello world", "W", "abc\ndef", "a\n\nb", " ", "WW W", "\u00a7lbold words", "tail\n", "\u03bb"};
        String[] codes = {"", "\u00a7a", "\u00a7l", "\u00a7c\u00a7o"};
        ChatComponentText root = new ChatComponentText(texts[r.nextInt(texts.length)]);
        root.style = new ChatStyle(codes[r.nextInt(codes.length)], r.nextInt(9));
        for (int i = 1; i < count; i++) {
            ChatComponentText c = new ChatComponentText(texts[r.nextInt(texts.length)]);
            c.style = new ChatStyle(codes[r.nextInt(codes.length)], r.nextInt(9));
            root.siblings.add(c);
        }
        return root;
    }

    private static ChatComponentText workload(int n) {
        ChatComponentText root = new ChatComponentText("a\nb");
        for (int i = 1; i < n; i++) root.siblings.add(new ChatComponentText("a\nb"));
        return root;
    }

    private static long time(ChatComponentText input, boolean old, int rounds) {
        long start = System.nanoTime();
        for (int i = 0; i < rounds; i++) {
            List<IChatComponent> out = old
                ? OriginalGuiUtilRenderComponents.func_178908_a(input, 90, FONT, false, true)
                : GuiUtilRenderComponents.func_178908_a(input, 90, FONT, false, true);
            sink += out.size();
        }
        return (System.nanoTime() - start) / rounds;
    }

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("bench")) {
            for (int n : new int[] {100, 1000, 4000}) {
                ChatComponentText in = workload(n);
                int rounds = n <= 100 ? 1000 : n <= 1000 ? 150 : 40;
                for (int i = 0; i < 3; i++) { time(in, true, rounds); time(in, false, rounds); }
                long[] a = new long[5], b = new long[5];
                for (int i = 0; i < a.length; i++) {
                    if ((i & 1) == 0) { a[i] = time(in, true, rounds); b[i] = time(in, false, rounds); }
                    else { b[i] = time(in, false, rounds); a[i] = time(in, true, rounds); }
                }
                Arrays.sort(a); Arrays.sort(b);
                System.out.printf("n=%d original=%.3f ms optimized=%.3f ms%n", n, a[2]/1e6, b[2]/1e6);
            }
            return;
        }
        Random r = new Random(123456789L);
        // Empty iterable, single component, duplicate content, formatting, newline and wrap boundaries.
        IChatComponent empty = new ChatComponentText("") {
            public Iterator<IChatComponent> iterator() { return Collections.<IChatComponent>emptyList().iterator(); }
        };
        if (!snapshot(OriginalGuiUtilRenderComponents.func_178908_a(empty, 2, FONT, false, true)).equals(
                snapshot(GuiUtilRenderComponents.func_178908_a(empty, 2, FONT, false, true)))) throw new AssertionError();
        for (int i = 0; i < 10000; i++) {
            Minecraft.getMinecraft().gameSettings.chatColours = (i & 1) == 0;
            compare(input(1 + r.nextInt(30), r), 2 + r.nextInt(25), (i & 2) == 0, (i & 4) == 0);
        }
        for (int n : new int[] {128, 129, 130, 2000}) {
            compare(workload(n), 90, false, true);
            compare(input(n, r), 8, true, false);
        }
        System.out.println("OK: 10009 differential cases");
    }
}
