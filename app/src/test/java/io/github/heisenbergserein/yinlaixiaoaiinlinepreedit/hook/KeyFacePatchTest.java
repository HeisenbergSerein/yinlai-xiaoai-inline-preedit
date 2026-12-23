package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.hook;

import org.junit.Test;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public final class KeyFacePatchTest {
    @Test
    public void patchMatchesOriginalLengthAndOffset() {
        assertEquals(142, KeyFacePatch.ORIGINAL_INSNS.length);
        assertEquals(0x52, KeyFacePatch.PATCH_OFFSET);
        assertEquals(22, KeyFacePatch.ORIGINAL_BLOCK.length);
        assertEquals(KeyFacePatch.ORIGINAL_BLOCK.length, KeyFacePatch.PATCH_BLOCK.length);

        byte[] slice = Arrays.copyOfRange(
                KeyFacePatch.ORIGINAL_INSNS,
                KeyFacePatch.PATCH_OFFSET,
                KeyFacePatch.PATCH_OFFSET + KeyFacePatch.ORIGINAL_BLOCK.length);
        assertArrayEquals(KeyFacePatch.ORIGINAL_BLOCK, slice);
    }

    @Test
    public void applyPatchOnlyChangesTargetBlock() {
        byte[] patched = KeyFacePatch.applyPatch(KeyFacePatch.ORIGINAL_INSNS);
        assertEquals(KeyFacePatch.ORIGINAL_INSNS.length, patched.length);

        int changed = 0;
        int patchEnd = KeyFacePatch.PATCH_OFFSET + KeyFacePatch.PATCH_BLOCK.length;
        for (int i = 0; i < patched.length; i++) {
            if (i >= KeyFacePatch.PATCH_OFFSET && i < patchEnd) {
                assertEquals(KeyFacePatch.PATCH_BLOCK[i - KeyFacePatch.PATCH_OFFSET], patched[i]);
                if (patched[i] != KeyFacePatch.ORIGINAL_INSNS[i]) {
                    changed++;
                }
            } else {
                assertEquals(KeyFacePatch.ORIGINAL_INSNS[i], patched[i]);
            }
        }
        assertTrue(changed > 0 && changed <= 22);
    }

    @Test(expected = IllegalArgumentException.class)
    public void applyPatchRejectsModifiedSignature() {
        byte[] modified = KeyFacePatch.ORIGINAL_INSNS.clone();
        modified[KeyFacePatch.PATCH_OFFSET] ^= 0x01;
        KeyFacePatch.applyPatch(modified);
    }

    @Test
    public void allSitesEqualLengthAndDistinct() {
        KeyFacePatch.Site[][] groups = {KeyFacePatch.KEYFACE_SITES};
        assertEquals(1, groups[0].length); assertEquals(8, groups[1].length); assertEquals(2, groups[2].length);
        for (KeyFacePatch.Site[] g : groups) for (KeyFacePatch.Site site : g) {
            assertEquals(site.name, site.orig.length, site.patched.length);
            assertEquals(site.name, site.blockOrig.length, site.blockPatch.length);
            assertFalse(site.name, Arrays.equals(site.orig, site.patched));
            assertArrayEquals(site.name, site.blockOrig,
                    Arrays.copyOfRange(site.orig, site.offset, site.offset + site.blockOrig.length));
            assertArrayEquals(site.name, site.blockPatch,
                    Arrays.copyOfRange(site.patched, site.offset, site.offset + site.blockPatch.length));
        }
    }

    @Test
    public void parseMapsLineAcceptsApkAndVdexIncludingSpacesAndDeleted() {
        String apkLine = "7a10000000-7a20000000 r--p 00000000 fe:0c 12345 "
                + "/data/app/~~abc==/com.xiaomi.type-xyz==/base.apk";
        KeyFacePatch.Mapping apk = KeyFacePatch.parseMapsLine(apkLine, "com.xiaomi.type");
        assertNotNull(apk);
        assertEquals(0x7a10000000L, apk.start);
        assertEquals(0x7a20000000L, apk.end);
        assertFalse(apk.writable);
        assertFalse(apk.shared);
        assertFalse(apk.isDirectWritable());
        assertEquals(KeyFacePatch.MappingKind.APK, apk.kind);

        String spacedVdex = "7b00000000-7b05000000 rw-p 00001000 fe:0c 99 "
                + "/data/app/my dir/com.xiaomi.type/oat/arm64/base.vdex (deleted)";
        KeyFacePatch.Mapping vdex = KeyFacePatch.parseMapsLine(spacedVdex, "com.xiaomi.type");
        assertNotNull(vdex);
        assertEquals(0x7b00000000L, vdex.start);
        assertEquals(0x7b05000000L, vdex.end);
        assertTrue(vdex.writable);
        assertFalse(vdex.shared);
        assertTrue(vdex.isDirectWritable());
        assertEquals(KeyFacePatch.MappingKind.VDEX, vdex.kind);

        String sharedLine = "7c00000000-7c01000000 rw-s 00000000 fe:0c 100 "
                + "/data/app/com.xiaomi.type/base.apk";
        KeyFacePatch.Mapping shared = KeyFacePatch.parseMapsLine(sharedLine, "com.xiaomi.type");
        assertNotNull(shared);
        assertTrue(shared.writable);
        assertTrue(shared.shared);
        assertFalse(shared.isDirectWritable());
    }

    @Test
    public void parseMapsLineFiltersNonCandidatesAndMalformedLines() {
        assertNull(KeyFacePatch.parseMapsLine(
                "7a10000000-7a20000000 ---p 00000000 fe:0c 1 /data/app/com.xiaomi.type/base.apk",
                "com.xiaomi.type"));
        assertNull(KeyFacePatch.parseMapsLine(
                "7a10000000-7a20000000 r--p 00000000 fe:0c 1 /data/app/com.other.app/base.apk",
                "com.xiaomi.type"));
        assertNull(KeyFacePatch.parseMapsLine(
                "7a10000000-7a20000000 r--p 00000000 fe:0c 1 /data/app/com.xiaomi.type.fake/base.apk",
                "com.xiaomi.type"));
        assertNull(KeyFacePatch.parseMapsLine(
                "7a10000000-7a20000000 r--x 00000000 fe:0c 1 /data/app/com.xiaomi.type/base.apk",
                "com.xiaomi.type"));
        assertNull(KeyFacePatch.parseMapsLine(
                "7a10000000-7a20000000 r-xp 00000000 fe:0c 1 /data/app/com.xiaomi.type/oat/arm64/base.odex",
                "com.xiaomi.type"));
        assertNull(KeyFacePatch.parseMapsLine(
                "7a10000000-7a20000000 r--p 00000000 fe:0c 1 [anon:libc_malloc]",
                "com.xiaomi.type"));
        assertNull(KeyFacePatch.parseMapsLine(
                "7a10000000-7a20000000 r--p 00000000 fe:0c 1",
                "com.xiaomi.type"));
        assertNull(KeyFacePatch.parseMapsLine(
                "00000000-00001000 r--p 00000000 fe:0c 1 /data/app/com.xiaomi.type/base.apk",
                "com.xiaomi.type"));
        assertNull(KeyFacePatch.parseMapsLine(
                "7a20000000-7a10000000 r--p 00000000 fe:0c 1 /data/app/com.xiaomi.type/base.apk",
                "com.xiaomi.type"));
        assertNull(KeyFacePatch.parseMapsLine(
                "nothex-7a20000000 r--p 00000000 fe:0c 1 /data/app/com.xiaomi.type/base.apk",
                "com.xiaomi.type"));
        assertNull(KeyFacePatch.parseMapsLine("malformed line", "com.xiaomi.type"));
        assertNull(KeyFacePatch.parseMapsLine("", "com.xiaomi.type"));
        assertNull(KeyFacePatch.parseMapsLine(null, "com.xiaomi.type"));
    }

    @Test
    public void findMatchesHandlesSingleMissMultipleAndLimit() {
        byte[] needle = KeyFacePatch.ORIGINAL_INSNS;
        byte[] buf = new byte[needle.length * 4 + 16];
        System.arraycopy(needle, 0, buf, 5, needle.length);
        System.arraycopy(needle, 0, buf, needle.length + 10, needle.length);
        System.arraycopy(needle, 0, buf, needle.length * 2 + 12, needle.length);

        List<Long> none = new ArrayList<>();
        KeyFacePatch.findMatches(new byte[300], 300, needle, 0x1000L, 300 - needle.length + 1, none, 4);
        assertTrue(none.isEmpty());

        List<Long> single = new ArrayList<>();
        KeyFacePatch.findMatches(buf, needle.length + 8, needle, 0x2000L, 9, single, 4);
        assertEquals(1, single.size());
        assertEquals(Long.valueOf(0x2005L), single.get(0));

        List<Long> all = new ArrayList<>();
        KeyFacePatch.findMatches(buf, buf.length, needle, 0x3000L, buf.length - needle.length + 1, all, 4);
        assertEquals(Arrays.asList(
                0x3005L,
                0x3000L + needle.length + 10,
                0x3000L + needle.length * 2 + 12), all);

        List<Long> capped = new ArrayList<>();
        KeyFacePatch.findMatches(buf, buf.length, needle, 0x4000L, buf.length - needle.length + 1, capped, 1);
        assertEquals(2, capped.size());

        List<Long> zeroAllowance = new ArrayList<>();
        KeyFacePatch.findMatches(buf, buf.length, needle, 0x5000L, buf.length - needle.length + 1, zeroAllowance, 0);
        assertEquals(1, zeroAllowance.size());
        assertEquals(Long.valueOf(0x5005L), zeroAllowance.get(0));

        List<Long> invalidLength = new ArrayList<>();
        KeyFacePatch.findMatches(new byte[]{1}, 2, new byte[]{1}, 0x6000L, 2, invalidLength, 1);
        assertTrue(invalidLength.isEmpty());
    }

    @Test
    public void scanBufferCrossesChunksWithoutDuplicatesOrMissesAndCapsOverflow() {
        byte[] needle = KeyFacePatch.ORIGINAL_INSNS;
        int n = needle.length;
        int chunkSize = n + 7; // uniqueLimit = 8
        byte[] data = new byte[n * 6 + 64];
        int[] offsets = {0, n + 2, n * 2 + 9, n * 3 + 17, n * 4 + 25, data.length - n};
        for (int off : offsets) {
            System.arraycopy(needle, 0, data, off, n);
        }

        ByteBuffer buf = ByteBuffer.wrap(data);
        byte[] chunk = new byte[chunkSize];

        List<Long> all = new ArrayList<>();
        KeyFacePatch.scanBuffer(buf, data.length, 0x10000L, needle, chunk, all, 10);
        List<Long> expected = new ArrayList<>();
        for (int off : offsets) {
            expected.add(0x10000L + off);
        }
        assertEquals(expected, all);

        List<Long> capped = new ArrayList<>();
        KeyFacePatch.scanBuffer(buf, data.length, 0x10000L, needle, chunk, capped, 4);
        assertEquals(5, capped.size());
        assertEquals(expected.subList(0, 5), capped);
    }

    @Test
    public void validateHitsEnforcesBoundsAndDisjointness() {
        long page = 4096L;
        KeyFacePatch.Mapping aligned = new KeyFacePatch.Mapping(
                0x10000L, 0x12000L, false, false, KeyFacePatch.MappingKind.APK);
        KeyFacePatch.Mapping unalignedStart = new KeyFacePatch.Mapping(
                0x10010L, 0x12000L, false, false, KeyFacePatch.MappingKind.APK);
        KeyFacePatch.Mapping unalignedEnd = new KeyFacePatch.Mapping(
                0x10000L, 0x11ff0L, false, false, KeyFacePatch.MappingKind.APK);

        assertNull(KeyFacePatch.validateHits(Arrays.asList(
                new KeyFacePatch.Hit(aligned, 0x10000L),
                new KeyFacePatch.Hit(aligned, 0x10200L)), page));
        assertEquals("hit-out-of-bounds", KeyFacePatch.validateHits(Arrays.asList(
                new KeyFacePatch.Hit(aligned, 0x0fff0L)), page));
        assertEquals("hit-out-of-bounds", KeyFacePatch.validateHits(Arrays.asList(
                new KeyFacePatch.Hit(aligned, 0x12000L - 10L)), page));
        assertEquals("overlapping-hits", KeyFacePatch.validateHits(Arrays.asList(
                new KeyFacePatch.Hit(aligned, 0x10100L),
                new KeyFacePatch.Hit(aligned, 0x10150L)), page));
        // 映射起止非页对齐时，pageStart/pageEnd 越出映射边界必须放弃
        assertEquals("page-bounds-invalid", KeyFacePatch.validateHits(Arrays.asList(
                new KeyFacePatch.Hit(unalignedStart, 0x10010L)), page));
        assertEquals("page-bounds-invalid", KeyFacePatch.validateHits(Arrays.asList(
                new KeyFacePatch.Hit(unalignedEnd, 0x11f00L)), page));
    }
}
