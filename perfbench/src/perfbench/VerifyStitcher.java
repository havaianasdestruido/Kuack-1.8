package perfbench;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.lax1dude.eaglercraft.v1_8.minecraft.EaglerTextureAtlasSprite;
import net.minecraft.client.renderer.texture.Stitcher;
import net.minecraft.util.MathHelper;

/**
 * Differential test exercising the REAL production net.minecraft.client.renderer.texture.Stitcher
 * against a verbatim unpruned vanilla Stitcher copy: verifies bit-for-bit identical atlas
 * dimensions, identical sprite order, and identical (originX, originY, rotated) placements across
 * uniform 16x16 packs, mixed non-square packs, mipmap levels, and power-of-2 / non-power-of-2 modes.
 */
public class VerifyStitcher {

    /** Verbatim vanilla Stitcher without maxFreeWidth/maxFreeHeight subtree pruning. */
    static final class VanillaStitcher {
        private final int mipmapLevel;
        private final Set<Holder> holders = new HashSet<Holder>(256);
        private final List<Slot> slots = new ArrayList<Slot>(256);
        private int currentWidth;
        private int currentHeight;
        private final int maxWidth;
        private final int maxHeight;
        private final boolean forcePow2;
        private final int maxTileDim;

        VanillaStitcher(int maxW, int maxH, boolean forcePow2, int maxTileDim, int mip) {
            this.maxWidth = maxW;
            this.maxHeight = maxH;
            this.forcePow2 = forcePow2;
            this.maxTileDim = maxTileDim;
            this.mipmapLevel = mip;
        }

        void addSprite(EaglerTextureAtlasSprite sprite) {
            Holder h = new Holder(sprite, mipmapLevel);
            if (maxTileDim > 0) h.setNewDimension(maxTileDim);
            holders.add(h);
        }

        void doStitch() {
            Holder[] arr = holders.toArray(new Holder[holders.size()]);
            Arrays.sort(arr);
            for (int i = 0; i < arr.length; ++i) {
                if (!allocateSlot(arr[i])) {
                    throw new RuntimeException("Unable to fit " + arr[i].sprite.getIconName());
                }
            }
            if (forcePow2) {
                currentWidth = MathHelper.roundUpToPowerOfTwo(currentWidth);
                currentHeight = MathHelper.roundUpToPowerOfTwo(currentHeight);
            }
        }

        List<EaglerTextureAtlasSprite> getStichSlots() {
            List<Slot> all = new ArrayList<Slot>();
            for (int i = 0; i < slots.size(); ++i) slots.get(i).getAll(all);
            List<EaglerTextureAtlasSprite> out = new ArrayList<EaglerTextureAtlasSprite>(all.size());
            for (int i = 0; i < all.size(); ++i) {
                Slot s = all.get(i);
                Holder h = s.holder;
                EaglerTextureAtlasSprite sp = h.sprite;
                sp.initSprite(currentWidth, currentHeight, s.originX, s.originY, h.rotated);
                out.add(sp);
            }
            return out;
        }

        int getCurrentWidth() { return currentWidth; }
        int getCurrentHeight() { return currentHeight; }

        static int getMipmapDim(int d, int mip) {
            return (d >> mip) + ((d & (1 << mip) - 1) == 0 ? 0 : 1) << mip;
        }

        private boolean allocateSlot(Holder h) {
            for (int i = 0; i < slots.size(); ++i) {
                if (slots.get(i).addSlot(h)) return true;
                h.rotate();
                if (slots.get(i).addSlot(h)) return true;
                h.rotate();
            }
            return expandAndAllocate(h);
        }

        private boolean expandAndAllocate(Holder h) {
            int i = Math.min(h.getWidth(), h.getHeight());
            boolean flag = currentWidth == 0 && currentHeight == 0;
            boolean flag1;
            if (forcePow2) {
                int j = MathHelper.roundUpToPowerOfTwo(currentWidth);
                int k = MathHelper.roundUpToPowerOfTwo(currentHeight);
                int l = MathHelper.roundUpToPowerOfTwo(currentWidth + i);
                int i1 = MathHelper.roundUpToPowerOfTwo(currentHeight + i);
                boolean f2 = l <= maxWidth;
                boolean f3 = i1 <= maxHeight;
                if (!f2 && !f3) return false;
                boolean f4 = j != l;
                boolean f5 = k != i1;
                if (f4 ^ f5) flag1 = !f4;
                else flag1 = f2 && j <= k;
            } else {
                boolean f6 = currentWidth + i <= maxWidth;
                boolean f7 = currentHeight + i <= maxHeight;
                if (!f6 && !f7) return false;
                flag1 = f6 && (flag || currentWidth <= currentHeight);
            }
            int j1 = Math.max(h.getWidth(), h.getHeight());
            if (MathHelper.roundUpToPowerOfTwo((!flag1 ? currentHeight : currentWidth) + j1)
                    > (!flag1 ? maxHeight : maxWidth)) {
                return false;
            }
            Slot slot;
            if (flag1) {
                if (h.getWidth() > h.getHeight()) h.rotate();
                if (currentHeight == 0) currentHeight = h.getHeight();
                slot = new Slot(currentWidth, 0, h.getWidth(), currentHeight);
                currentWidth += h.getWidth();
            } else {
                slot = new Slot(0, currentHeight, currentWidth, h.getHeight());
                currentHeight += h.getHeight();
            }
            slot.addSlot(h);
            slots.add(slot);
            return true;
        }

        static final class Holder implements Comparable<Holder> {
            final EaglerTextureAtlasSprite sprite;
            final int width, height, mip;
            boolean rotated;
            float scaleFactor = 1.0F;

            Holder(EaglerTextureAtlasSprite sp, int mip) {
                this.sprite = sp;
                this.width = sp.getIconWidth();
                this.height = sp.getIconHeight();
                this.mip = mip;
                this.rotated = getMipmapDim(height, mip) > getMipmapDim(width, mip);
            }

            int getWidth() {
                return rotated ? getMipmapDim((int) ((float) height * scaleFactor), mip)
                        : getMipmapDim((int) ((float) width * scaleFactor), mip);
            }

            int getHeight() {
                return rotated ? getMipmapDim((int) ((float) width * scaleFactor), mip)
                        : getMipmapDim((int) ((float) height * scaleFactor), mip);
            }

            void rotate() { rotated = !rotated; }

            void setNewDimension(int dim) {
                if (width > dim && height > dim) {
                    scaleFactor = (float) dim / (float) Math.min(width, height);
                }
            }

            public int compareTo(Holder o) {
                int i;
                if (getHeight() == o.getHeight()) {
                    if (getWidth() == o.getWidth()) {
                        if (sprite.getIconName() == null) return o.sprite.getIconName() == null ? 0 : -1;
                        return sprite.getIconName().compareTo(o.sprite.getIconName());
                    }
                    i = getWidth() < o.getWidth() ? 1 : -1;
                } else {
                    i = getHeight() < o.getHeight() ? 1 : -1;
                }
                return i;
            }
        }

        static final class Slot {
            final int originX, originY, width, height;
            List<Slot> subSlots;
            Holder holder;

            Slot(int x, int y, int w, int h) {
                originX = x; originY = y; width = w; height = h;
            }

            boolean addSlot(Holder h) {
                if (holder != null) return false;
                int i = h.getWidth(), j = h.getHeight();
                if (i <= width && j <= height) {
                    if (i == width && j == height) {
                        holder = h;
                        return true;
                    }
                    if (subSlots == null) {
                        subSlots = new ArrayList<Slot>(1);
                        subSlots.add(new Slot(originX, originY, i, j));
                        int k = width - i, l = height - j;
                        if (l > 0 && k > 0) {
                            int i1 = Math.max(height, k);
                            int j1 = Math.max(width, l);
                            if (i1 >= j1) {
                                subSlots.add(new Slot(originX, originY + j, i, l));
                                subSlots.add(new Slot(originX + i, originY, k, height));
                            } else {
                                subSlots.add(new Slot(originX + i, originY, k, j));
                                subSlots.add(new Slot(originX, originY + j, width, l));
                            }
                        } else if (k == 0) {
                            subSlots.add(new Slot(originX, originY + j, i, l));
                        } else if (l == 0) {
                            subSlots.add(new Slot(originX + i, originY, k, j));
                        }
                    }
                    for (int m = 0; m < subSlots.size(); ++m) {
                        if (subSlots.get(m).addSlot(h)) return true;
                    }
                    return false;
                }
                return false;
            }

            void getAll(List<Slot> out) {
                if (holder != null) out.add(this);
                else if (subSlots != null) {
                    for (int i = 0; i < subSlots.size(); ++i) subSlots.get(i).getAll(out);
                }
            }
        }
    }

    static EaglerTextureAtlasSprite makeSprite(String name, int w, int h) {
        EaglerTextureAtlasSprite s = new EaglerTextureAtlasSprite(name);
        s.setIconWidth(w);
        s.setIconHeight(h);
        return s;
    }

    public static void main(String[] args) {
        Random rng = new Random(0x5717C407L);
        long checks = 0, failures = 0;
        int[] dims = { 8, 12, 16, 16, 16, 16, 24, 32, 48, 64 };

        for (int trial = 0; trial < 80; ++trial) {
            boolean forcePow2 = (trial & 1) == 0;
            int mip = (trial % 3 == 0) ? 4 : 0;
            int count = (trial < 10) ? (50 + trial * 70) : (20 + rng.nextInt(400));
            boolean uniform = (trial % 4 == 0);

            Stitcher real = new Stitcher(4096, 4096, forcePow2, 0, mip);
            VanillaStitcher ref = new VanillaStitcher(4096, 4096, forcePow2, 0, mip);

            for (int i = 0; i < count; ++i) {
                int w = uniform ? 16 : dims[rng.nextInt(dims.length)];
                int h = uniform ? 16 : dims[rng.nextInt(dims.length)];
                String name = "tex_" + i;
                real.addSprite(makeSprite(name, w, h));
                ref.addSprite(makeSprite(name, w, h));
            }

            real.doStitch();
            ref.doStitch();

            ++checks;
            if (real.getCurrentWidth() != ref.getCurrentWidth()
                    || real.getCurrentHeight() != ref.getCurrentHeight()) {
                ++failures;
                System.out.println("MISMATCH atlas dims at trial " + trial);
            }

            List<EaglerTextureAtlasSprite> outReal = real.getStichSlots();
            List<EaglerTextureAtlasSprite> outRef = ref.getStichSlots();
            ++checks;
            if (outReal.size() != outRef.size()) {
                ++failures;
                System.out.println("MISMATCH slot count at trial " + trial);
                continue;
            }
            for (int i = 0; i < outReal.size(); ++i) {
                EaglerTextureAtlasSprite a = outReal.get(i);
                EaglerTextureAtlasSprite b = outRef.get(i);
                ++checks;
                if (!a.getIconName().equals(b.getIconName())
                        || a.getOriginX() != b.getOriginX()
                        || a.getOriginY() != b.getOriginY()
                        || Float.floatToRawIntBits(a.getMinU()) != Float.floatToRawIntBits(b.getMinU())
                        || Float.floatToRawIntBits(a.getMaxU()) != Float.floatToRawIntBits(b.getMaxU())
                        || Float.floatToRawIntBits(a.getMinV()) != Float.floatToRawIntBits(b.getMinV())
                        || Float.floatToRawIntBits(a.getMaxV()) != Float.floatToRawIntBits(b.getMaxV())) {
                    ++failures;
                    System.out.println("MISMATCH placement at trial " + trial + " sprite=" + a.getIconName());
                    break;
                }
            }
        }

        System.out.println("checks=" + checks + " failures=" + failures);
        if (failures != 0) {
            throw new AssertionError("Stitcher placement changed");
        }
    }
}
