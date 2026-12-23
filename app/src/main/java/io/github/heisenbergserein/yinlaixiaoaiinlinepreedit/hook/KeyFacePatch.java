package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.hook;

import android.system.Os;
import android.system.OsConstants;

import java.io.BufferedReader;
import java.io.FileDescriptor;
import java.io.FileReader;
import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.PackageNames;

/**
 * 一次性内存修补宿主 dex 显示逻辑，零 Hook、零常驻、零写盘。三组独立成败：
 * keyface 键面小写 v→ü；longpress 长按 v→Ü/ü；display 拼音显示 v→ü（只改显示末端）。
 */
public final class KeyFacePatch {
    private static final String PROC_MAPS_PATH = "/proc/self/maps";
    private static final String DELETED_SUFFIX = " (deleted)";
    private static final int MAX_HITS = 4, SCAN_CHUNK_BYTES = 256 * 1024;
    private static final long MAX_MAPPING_BYTES = 256L * 1024 * 1024, MAX_PAGE_SIZE = 1024L * 1024;

    static final int PATCH_OFFSET = 0x52;
    static final byte[] ORIGINAL_INSNS = hexToBytes(
            "6e100a8102006e100a810500120038033f00542372a56201eca9321303002837"
                    + "52226da5130361003623080013037b00353204008e22280e1303410036232800"
                    + "13035b00353224008e227110308002000a0239040b007110338002000a027110"
                    + "6c8102000c0211026203659832350b007110338002000a0271106c8102000c02"
                    + "110271106c8102000c0211021100");
    static final byte[] ORIGINAL_BLOCK = hexToBytes("39040b007110338002000a0271106c8102000c021102");
    static final byte[] PATCH_BLOCK = hexToBytes("39040b0013037600333207001302fc00280300000000");
    private static final AtomicBoolean ATTEMPTED = new AtomicBoolean();

    static final class Site {
        final String name;
        final byte[] orig, patched, blockOrig, blockPatch;
        final int offset;
        Site(String name, String origHex, String patchedHex) {
            this.name = name; this.orig = hexToBytes(origHex); this.patched = hexToBytes(patchedHex);
            this.offset = 0; this.blockOrig = orig; this.blockPatch = patched;
            if (orig.length != patched.length) throw new IllegalArgumentException(name);
        }
        Site(String name, byte[] orig, byte[] patched, int offset, byte[] blockOrig, byte[] blockPatch) {
            this.name = name; this.orig = orig; this.patched = patched;
            this.offset = offset; this.blockOrig = blockOrig; this.blockPatch = blockPatch;
        }
    }

    static final Site[] KEYFACE_SITES = {
            new Site("fq2.D", ORIGINAL_INSNS, applyPatch(ORIGINAL_INSNS), PATCH_OFFSET, ORIGINAL_BLOCK, PATCH_BLOCK)};
    // 长按四站点：拼音 [Ü,_,ü] / 英文 [V,_,v]，构造点按 isEnglish 选择，默认选中 "_" 不变。
    static final Site[] LONGPRESS_SITES = {
            new Site("wc4.c",
                    "1a04bb7d1a054fe61a06a0732430712c46050c0471102fba04000c167701928054000c1a131376001a14bb7d7709796913000c331a0485101a05e7ec38000500081504002803081505003800030028020754",
                    "1a04bb7d1a0523ea380004001a054fe66e10698105000c062430712c46050c0471102fba04000c167701928054000c1a131376001a14bb7d7709796913000c331a158510390004001a15e7ec080415000000"),
            new Site("wc4.b",
                    "1a02bb7d1a034fe61a04a0732430712c24030c0271102fba02000c05770192803d000c09130276001a03bb7d12047709796902000c2f1a0285101a03e7ec380004000724280207343800030028020732",
                    "1a02bb7d1a0323ea380004001a034fe66e10698103000c042430712c24030c0271102fba02000c05770192803d000c09130276001a03bb7d12047709796902000c2f1a048510390004001a04e7ec0742"),
            new Site("if2.e",
                    "1a00bb7d1a024fe61a08a0732430712c08020c0071102fba00000c1f131c76001a1dbb7d77080ab619000c321a0085101a02e7ec380f0500081e00002803081e0200380f030028020720",
                    "1a00bb7d1a0223ea380f04001a024fe66e10698102000c082430712c08020c0071102fba00000c1f131c76001a1dbb7d77080ab619000c321a1e8510390f04001a1ee7ec08001e000000"),
            new Site("h04.init",
                    "1a09bb7d1a014fe61a02a0732430712c92010c0971102fba09000c04130176001a02bb7d7406957500000c095b0918531a0985101a06e7ec380a0400079328020763380a030028020769",
                    "1a09bb7d1a0123ea380a04001a014fe66e10698101000c022430712c92010c0971102fba09000c04130176001a02bb7d7406957500000c095b0918531a038510390a04001a03e7ec0739"),
            // 分号段恢复被 v/b 段压缩掉的 "："（句号键第4项）与 "；"（逗号键第3项）寄存器。
            new Site("wc4.c;",
                    "1a04ac101a06e8ec38000500081504002803081506003800030028020764",
                    "1a15ac10390004001a15e8ec080415001a05e7ec1a06e8ec000000000000"),
            new Site("wc4.b;",
                    "1a02ac101a03e8ec380004000724280207343800030028020732",
                    "1a04ac10390004001a04e8ec07421a03e7ec0835030000000000"),
            new Site("if2.e;",
                    "1a00ac101a08e8ec380f0500081e00002803081e0800380f030028020780",
                    "1a1eac10390f04001a1ee8ec08001e001a02e7ec1a08e8ec000000000000"),
            new Site("h04.init;",
                    "1a09ac101a07e8ec380a0400079328020773380a030028020779",
                    "1a03ac10390a04001a03e8ec07391a06e7ec1a07e8ec00000000")};

    // 拼音显示两站点：输入框段用已过滤串 replace 后写 composing；候选只改第一参拼音串，手写提示不动。
    static final Site[] DISPLAY_SITES = {
            new Site("ph1.c",
                    "620a22106e10e73800000c0a620422101f04e316380a040054a374047120c4c634000a0a380a19006e10b1cb08000c08620a099532a811006e10273900000c081a0a0e051a00000071308ec2ab000c0a6e206d25a800",
                    "620a22106e10e73800000c0a620422101f04e316380a040054a374047120c4c634000a0a380a19006e10b1cb08000c08620a099532a811006e10273900000c08130a76001300fc006e305a81a7000c0a6e206d25a800"),
            new Site("m96.c0",
                    "6e100a8102006e100a810400120038030f0072100b8003000a013d01090072100b8002000a01390103002802070338030b00220208056204e857120070400120320411022203080512107040012023041103",
                    "120038030f0072100b8003000a013d01090072100b8002000a01390103002810130176001303fc006e305a8112030c022203080512107040012023041103220208056204e857120070400120320411020000"),
            new Site("cb2.p",
                    "620222101f02e3163803050054337404280207c37120c4c632000a022073cc101a090e053803180038022a006e10b1cb01000c0262030995323222001f07cc1054725c3f71308ec2920d0c027220fd68240028152073c9113803ce0038020d006e10b1cb01000c0262030995323205007220fd68d4007801c38a1500",
                    "6202221038030400543374047120c4c632000a026e10b1cb01000c03620e099533e3030012022073cc101a090e0538031800380225001f07cc1054725c3f71308ec2920d0c02130376001307fc006e305a8132070c027220fd68240028102073c9113803c900380205007220fd68d4007801c38a1500000000000000")};

    private static final class Group {
        final String name; final Site[] sites; final boolean multiHit;
        Group(String name, Site[] sites, boolean multiHit) { this.name = name; this.sites = sites; this.multiHit = multiHit; }
    }
    private static final Group[] GROUPS = {
            new Group("keyface", KEYFACE_SITES, true),
            new Group("longpress", LONGPRESS_SITES, false),
            new Group("display", DISPLAY_SITES, false)};

    private KeyFacePatch() {}

    @FunctionalInterface
    public interface Deoptimizer { boolean deoptimize(Executable executable); }
    public enum Code { PATCHED, APPLIED_UNCONFIRMED, FAILED }

    public static final class Result {
        public final String name;
        public final Code code;
        public final String detail;
        private Result(String name, Code code, String detail) { this.name = name; this.code = code; this.detail = detail; }
        private static Result patched(String name, String d, boolean confirmed) {
            return new Result(name, confirmed ? Code.PATCHED : Code.APPLIED_UNCONFIRMED, d);
        }
        private static Result failed(String name, String d) { return new Result(name, Code.FAILED, d); }
    }

    enum MappingKind { APK, VDEX }
    static final class Mapping {
        final long start, end;
        final boolean writable, shared;
        final MappingKind kind;
        Mapping(long start, long end, boolean writable, boolean shared, MappingKind kind) {
            this.start = start; this.end = end; this.writable = writable; this.shared = shared; this.kind = kind;
        }
        boolean isDirectWritable() { return writable && !shared; }
    }

    static final class Hit {
        final Site site;
        final Mapping mapping;
        final long address;
        Hit(Site site, Mapping mapping, long address) { this.site = site; this.mapping = mapping; this.address = address; }
        Hit(Mapping mapping, long address) { this(KEYFACE_SITES[0], mapping, address); }
    }

    /** 仅在主进程 onPackageReady 调用一次；三组独立成败，失败静默降级不崩宿主。 */
    public static List<Result> tryPatchAll(ClassLoader hostClassLoader, Deoptimizer deoptimizer) {
        if (!ATTEMPTED.compareAndSet(false, true)) {
            return Collections.singletonList(Result.failed("all", "already-attempted"));
        }
        List<Result> results = new ArrayList<>();
        if (hostClassLoader == null || deoptimizer == null) {
            for (Group g : GROUPS) results.add(Result.failed(g.name, "null-arg"));
            return results;
        }
        List<Mapping> mappings = new ArrayList<>();
        int apkMaps = 0, vdexMaps = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(PROC_MAPS_PATH))) {
            for (String line; (line = reader.readLine()) != null; ) {
                Mapping m = parseMapsLine(line, PackageNames.HOST_PACKAGE);
                if (m != null) { mappings.add(m); if (m.kind == MappingKind.VDEX) vdexMaps++; else apkMaps++; }
            }
        } catch (Throwable t) {
            for (Group g : GROUPS) results.add(Result.failed(g.name, "maps-read-" + reasonClass(t)));
            return results;
        }
        if (mappings.isEmpty()) {
            for (Group g : GROUPS) results.add(Result.failed(g.name, "no-candidate-maps"));
            return results;
        }
        final DirectBufferAccess access;
        final long pageSize;
        try {
            access = DirectBufferAccess.acquire();
            pageSize = Os.sysconf(OsConstants._SC_PAGESIZE);
        } catch (Throwable t) {
            for (Group g : GROUPS) results.add(Result.failed(g.name, "setup-" + reasonClass(t)));
            return results;
        }
        if (pageSize <= 0L || pageSize > MAX_PAGE_SIZE || (pageSize & (pageSize - 1L)) != 0L) {
            for (Group g : GROUPS) results.add(Result.failed(g.name, "invalid-pagesize=" + pageSize));
            return results;
        }
        Set<Long> anonPages = new HashSet<>();
        for (Group g : GROUPS) {
            try {
                results.add(tryGroup(g, hostClassLoader, deoptimizer, mappings, access, pageSize, anonPages, apkMaps, vdexMaps));
            } catch (Throwable t) {
                results.add(Result.failed(g.name, "group-" + reasonClass(t)));
            }
        }
        return results;
    }

    private static Result tryGroup(Group group, ClassLoader loader, Deoptimizer deoptimizer,
            List<Mapping> mappings, DirectBufferAccess access, long pageSize,
            Set<Long> anonPages, int apkMaps, int vdexMaps) throws Throwable {
        final Executable[] deoptTargets;
        try {
            deoptTargets = resolveDeopt(group.name, loader);
        } catch (ClassNotFoundException | NoSuchMethodException missing) {
            return Result.failed(group.name, "resolve-" + reasonClass(missing));
        }
        if (deoptTargets == null) return Result.failed(group.name, "resolve-ambiguous");
        // vdex 可能不含 dex 本体（dex 未压缩存于 APK 时 ART 直接 mmap APK 里的 dex），
        // 故先扫 vdex、整组齐了才用，否则扫 APK；只补实际命中的那一份。
        boolean[] incomplete = {false};
        List<Hit> hits = scanGroup(group, mappings, access, MappingKind.VDEX, incomplete);
        if (hits == null) hits = scanGroup(group, mappings, access, MappingKind.APK, incomplete);
        if (hits == null) {
            return Result.failed(group.name, (incomplete[0] ? "scan-too-large" : "no-hit")
                    + ",apkMaps=" + apkMaps + ",vdexMaps=" + vdexMaps);
        }
        String boundsErr = validateHits(hits, pageSize);
        if (boundsErr != null) return Result.failed(group.name, boundsErr);
        int directCount = 0, mmapCount = 0, patchedCount = 0;
        String firstFailure = null;
        List<Hit> patchedHits = new ArrayList<>();
        for (Hit hit : hits) {
            String outcome = patchHit(hit, pageSize, access, anonPages);
            if ("direct".equals(outcome)) { directCount++; patchedCount++; patchedHits.add(hit); }
            else if ("mmap".equals(outcome)) { mmapCount++; patchedCount++; patchedHits.add(hit); }
            else { firstFailure = outcome; break; }
        }
        String src = hits.get(0).mapping.kind == MappingKind.VDEX ? "vdex" : "apk";
        String rw = directCount > 0 && mmapCount > 0 ? "mixed"
                : (directCount > 0 ? "direct" : (mmapCount > 0 ? "mmap" : "none"));
        StringBuilder detail = new StringBuilder("hits=").append(hits.size())
                .append(",patched=").append(patchedCount)
                .append(",src=").append(src).append(",rw=").append(rw)
                .append(",apkMaps=").append(apkMaps).append(",vdexMaps=").append(vdexMaps);
        if (patchedCount != hits.size()) {
            boolean rollback = true;
            for (Hit h : patchedHits) rollback &= tryRestore(null, access, h.address + h.site.offset, h.site.blockOrig);
            return Result.failed(group.name, detail.append(",err=").append(firstFailure)
                    .append(",rollback=").append(rollback).toString());
        }
        // 先补字节码再 deopt，避免扫描窗口内把未补版本 JIT 固化；deopt 失败只降为未确认，不回滚。
        StringBuilder deopt = new StringBuilder();
        boolean confirmed = !incomplete[0];
        for (Executable e : deoptTargets) {
            String r = runDeopt(deoptimizer, e);
            deopt.append("true".equals(r) ? 't' : 'f');
            if (!"true".equals(r)) confirmed = false;
        }
        detail.append(",deopt=").append(deopt);
        if (incomplete[0]) detail.append(",scan-incomplete");
        if (!confirmed) detail.append(",activation-unconfirmed");
        return Result.patched(group.name, detail.toString(), confirmed);
    }

    /** 整组齐了返回 hits（multiHit 组 1..MAX_HITS，其余每站点恰 1 次），否则 null。单遍扫映射、逐块匹配全组签名。 */
    private static List<Hit> scanGroup(Group group, List<Mapping> mappings, DirectBufferAccess access,
            MappingKind kind, boolean[] incomplete) throws Throwable {
        int maxHits = group.multiHit ? MAX_HITS : 1;
        List<List<Hit>> hitsBySite = new ArrayList<>();
        for (int i = 0; i < group.sites.length; i++) hitsBySite.add(new ArrayList<>());
        byte[][] patterns = new byte[group.sites.length][];
        int maxLen = 0;
        for (int i = 0; i < patterns.length; i++) {
            patterns[i] = group.sites[i].orig;
            maxLen = Math.max(maxLen, patterns[i].length);
        }
        byte[] chunk = new byte[SCAN_CHUNK_BYTES];
        for (Mapping m : mappings) {
            if (m.kind != kind) continue;
            long totalLen = m.end - m.start;
            if (totalLen <= 0) continue;
            if (totalLen > MAX_MAPPING_BYTES) { incomplete[0] = true; continue; }
            List<List<Long>> local = new ArrayList<>();
            int[] allowances = new int[patterns.length];
            for (int i = 0; i < patterns.length; i++) {
                local.add(new ArrayList<>());
                allowances[i] = maxHits - hitsBySite.get(i).size();
            }
            scanBufferMulti(access.wrap(m.start, (int) totalLen, true), (int) totalLen, m.start,
                    patterns, chunk, local, allowances);
            for (int i = 0; i < patterns.length; i++) {
                for (Long addr : local.get(i)) hitsBySite.get(i).add(new Hit(group.sites[i], m, addr));
                if (hitsBySite.get(i).size() > maxHits) return null;
            }
        }
        List<Hit> all = new ArrayList<>();
        for (int i = 0; i < group.sites.length; i++) {
            if (group.multiHit ? hitsBySite.get(i).isEmpty() : hitsBySite.get(i).size() != 1) return null;
            all.addAll(hitsBySite.get(i));
        }
        return all;
    }

    private static Class<?> cls(ClassLoader loader, String name) throws ClassNotFoundException {
        return Class.forName(name, false, loader); // initialize=false 避免提前触发宿主类 <clinit>
    }

    private static Executable[] resolveDeopt(String group, ClassLoader loader)
            throws ClassNotFoundException, NoSuchMethodException {
        switch (group) {
            case "keyface": {
                Class<?> fq2 = cls(loader, "fq2"), so2 = cls(loader, "so2"), q05 = cls(loader, "q05");
                Method d = fq2.getDeclaredMethod("D", so2, boolean.class, boolean.class, q05);
                if (d.getReturnType() != String.class) return null;
                Method a = null;
                for (Method m : fq2.getDeclaredMethods()) {
                    if (!"a".equals(m.getName()) || m.getReturnType() != void.class
                            || m.getParameterCount() != 32 || m.getParameterTypes()[0] != so2) continue;
                    if (a != null) return null;
                    a = m;
                }
                return a == null ? null : new Executable[]{d, a};
            }
            case "longpress": {
                Class<?> wc4 = cls(loader, "wc4"), if2 = cls(loader, "if2"), h04 = cls(loader, "h04");
                Class<?> q05 = cls(loader, "q05");
                return new Executable[]{
                        wc4.getDeclaredMethod("c", String.class, Integer.class, String.class, boolean.class,
                                q05, float.class, Float.class, Float.class, List.class,
                                float.class, float.class, float.class),
                        wc4.getDeclaredMethod("b", String.class, Integer.class, String.class, boolean.class,
                                float.class, float.class, float.class, float.class),
                        if2.getDeclaredMethod("e", Integer.class, String.class, String.class, boolean.class),
                        h04.getDeclaredConstructor(boolean.class, boolean.class, boolean.class)};
            }
            default: { // display
                Class<?> ph1 = cls(loader, "ph1"), m96 = cls(loader, "m96"), vu5 = cls(loader, "vu5");
                Class<?> vr = cls(loader, "vr"), ru1 = cls(loader, "ru1"), ej0 = cls(loader, "ej0");
                Class<?> ky1 = cls(loader, "ky1"), cb2 = cls(loader, "cb2"), bj2 = cls(loader, "bj2");
                Class<?> du1 = cls(loader, "du1"), ug1 = cls(loader, "ug1");
                Class<?> svc = cls(loader, "com.mi.ime.MiInputMethodService");
                Class<?> f0 = cls(loader, "kotlin.jvm.functions.Function0");
                return new Executable[]{
                        ph1.getDeclaredMethod("c", vr, int.class, ru1, ej0),
                        m96.getDeclaredMethod("c0", String.class, String.class, List.class),
                        vu5.getDeclaredMethod("y", svc, String.class, List.class, boolean.class, ky1),
                        vu5.getDeclaredMethod("j", svc, List.class, String.class, List.class, boolean.class,
                                du1, f0, ru1, boolean.class, Long.class, boolean.class, f0,
                                Boolean.class, cls(loader, "cr2"), f0, String.class,
                                cls(loader, "rv1"), int.class, int.class),
                        ug1.getDeclaredMethod("p", Object.class),
                        cb2.getDeclaredMethod("p", vr, bj2,
                                cls(loader, "android.view.inputmethod.EditorInfo"), du1, f0, ru1)};
            }
        }
    }

    private static String runDeopt(Deoptimizer deoptimizer, Executable executable) {
        try { return String.valueOf(deoptimizer.deoptimize(executable)); }
        catch (Throwable t) { return "err:" + reasonClass(t); }
    }

    static Mapping parseMapsLine(String line, String packageMarker) {
        if (line == null || packageMarker == null || packageMarker.isEmpty()) return null;
        String[] parts = line.trim().split("\\s+", 6);
        if (parts.length < 6) return null;
        String perms = parts[1];
        if (perms.length() != 4 || perms.charAt(0) != 'r' || "w-".indexOf(perms.charAt(1)) < 0
                || perms.charAt(2) != '-' || "ps".indexOf(perms.charAt(3)) < 0) return null;
        String path = parts[5];
        int at = path.indexOf("/" + packageMarker), after = at + packageMarker.length() + 1;
        if (at < 0 || (after < path.length() && path.charAt(after) != '/' && path.charAt(after) != '-')) return null;
        if (path.endsWith(DELETED_SUFFIX)) {
            path = path.substring(0, path.length() - DELETED_SUFFIX.length());
        }
        MappingKind kind = path.endsWith(".apk") ? MappingKind.APK
                : (path.endsWith(".vdex") ? MappingKind.VDEX : null);
        if (kind == null) return null;
        int dash = parts[0].indexOf('-');
        if (dash <= 0 || dash >= parts[0].length() - 1) return null;
        try {
            long start = Long.parseLong(parts[0].substring(0, dash), 16);
            long end = Long.parseLong(parts[0].substring(dash + 1), 16);
            if (start <= 0L || end <= start) return null;
            return new Mapping(start, end, perms.charAt(1) == 'w', perms.charAt(3) == 's', kind);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    static void scanBuffer(ByteBuffer buffer, int totalLen, long baseAddress,
                           byte[] pattern, byte[] chunk, List<Long> out, int remainingAllowance) {
        List<List<Long>> outs = new ArrayList<>();
        outs.add(out);
        scanBufferMulti(buffer, totalLen, baseAddress, new byte[][]{pattern}, chunk, outs,
                new int[]{remainingAllowance});
    }

    /** 单遍读映射，逐块对全部签名匹配；块间重叠取最长签名，命中不重不漏。 */
    static void scanBufferMulti(ByteBuffer buffer, int totalLen, long baseAddress,
            byte[][] patterns, byte[] chunk, List<List<Long>> outs, int[] allowances) {
        int maxLen = 0;
        for (byte[] pattern : patterns) maxLen = Math.max(maxLen, pattern.length);
        if (maxLen == 0 || chunk.length < maxLen) return;
        int[] stopSizes = new int[patterns.length];
        for (int i = 0; i < patterns.length; i++) stopSizes[i] = outs.get(i).size() + allowances[i];
        for (int offset = 0; offset < totalLen; ) {
            int readLen = Math.min(chunk.length, totalLen - offset);
            buffer.position(offset);
            buffer.get(chunk, 0, readLen);
            boolean last = offset + readLen >= totalLen;
            int uniqueLimit = last ? readLen : readLen - (maxLen - 1);
            for (int i = 0; i < patterns.length; i++) {
                findMatches(chunk, readLen, patterns[i], baseAddress + offset, uniqueLimit,
                        outs.get(i), stopSizes[i] - outs.get(i).size());
            }
            if (last) break;
            offset += uniqueLimit;
        }
    }

    static void findMatches(byte[] haystack, int length, byte[] needle,
                            long baseAddress, int uniqueLimit, List<Long> out, int remainingAllowance) {
        if (haystack == null || needle == null || needle.length == 0
                || length < needle.length || length > haystack.length || uniqueLimit <= 0 || remainingAllowance < 0) return;
        int stopSize = out.size() + remainingAllowance;
        int maxStart = Math.min(uniqueLimit - 1, length - needle.length);
        byte first = needle[0];
        for (int i = 0; i <= maxStart; i++) {
            if (haystack[i] != first) continue;
            boolean matched = true;
            for (int j = 1; j < needle.length; j++) {
                if (haystack[i + j] != needle[j]) { matched = false; break; }
            }
            if (matched) {
                out.add(baseAddress + i);
                if (out.size() > stopSize) return;
            }
        }
    }

    static String validateHits(List<Hit> hits, long pageSize) {
        long pageMask = ~(pageSize - 1L);
        for (int i = 0; i < hits.size(); i++) {
            Hit h = hits.get(i);
            long hitAddr = h.address, hitEnd = hitAddr + h.site.orig.length;
            if (hitAddr < h.mapping.start || hitEnd <= hitAddr || hitEnd > h.mapping.end) return "hit-out-of-bounds";
            long patchAddr = hitAddr + h.site.offset, patchEnd = patchAddr + h.site.blockPatch.length;
            if (patchEnd > Long.MAX_VALUE - (pageSize - 1L)) return "page-bounds-invalid";
            long pageStart = patchAddr & pageMask, pageEnd = (patchEnd + pageSize - 1L) & pageMask;
            if (pageStart < h.mapping.start || pageEnd <= pageStart
                    || pageEnd > h.mapping.end || pageEnd - pageStart > 2L * pageSize) {
                return "page-bounds-invalid";
            }
            for (int j = 0; j < i; j++) {
                long prev = hits.get(j).address;
                if (hitAddr < prev + hits.get(j).site.orig.length && prev < hitEnd) return "overlapping-hits";
            }
        }
        return null;
    }

    private static String patchHit(Hit hit, long pageSize, DirectBufferAccess access, Set<Long> anonPages) {
        long hitAddr = hit.address, patchAddr = hitAddr + hit.site.offset, patchEnd = patchAddr + hit.site.blockPatch.length;
        try {
            if (!Arrays.equals(readBytes(access, hitAddr, hit.site.orig.length), hit.site.orig)) {
                return "signature-changed";
            }
            if (hit.mapping.isDirectWritable()) {
                return patchDirect(access, hit, "direct");
            }
            long pageMask = ~(pageSize - 1L);
            long pageStart = patchAddr & pageMask, pageEnd = (patchEnd + pageSize - 1L) & pageMask;
            boolean allAnon = true;
            for (long p = pageStart; p < pageEnd; p += pageSize) {
                if (!anonPages.contains(p)) { allAnon = false; break; }
            }
            return allAnon
                    ? patchDirect(access, hit, "mmap")
                    : patchMmap(access, hit, pageStart, pageEnd, pageSize, anonPages);
        } catch (Throwable t) {
            return "patch-" + reasonClass(t);
        }
    }

    private static String patchDirect(DirectBufferAccess access, Hit hit, String label) {
        long hitAddr = hit.address, patchAddr = hitAddr + hit.site.offset;
        ByteBuffer buf = null;
        boolean dirty = false;
        try {
            buf = access.wrap(patchAddr, hit.site.blockPatch.length, false);
            dirty = true;
            buf.put(hit.site.blockPatch, 0, hit.site.blockPatch.length);
            if (Arrays.equals(readBytes(access, hitAddr, hit.site.patched.length), hit.site.patched)) return label;
            return tryRestore(buf, access, patchAddr, hit.site.blockOrig)
                    ? label + "-verify-failed" : label + "-verify-restore-failed";
        } catch (Throwable t) {
            if (!dirty) return label + "-" + reasonClass(t);
            return label + "-" + reasonClass(t)
                    + (tryRestore(buf, access, patchAddr, hit.site.blockOrig) ? "-restored" : "-restore-failed");
        }
    }

    private static String patchMmap(DirectBufferAccess access, Hit hit,
                                    long pageStart, long pageEnd, long pageSize, Set<Long> anonPages) throws Throwable {
        long hitAddr = hit.address, patchAddr = hitAddr + hit.site.offset;
        long patchEnd = patchAddr + hit.site.blockPatch.length;
        int n = (int) ((pageEnd - pageStart) / pageSize);
        long[] addrs = new long[n];
        byte[][] backups = new byte[n][], writes = new byte[n][];
        boolean[] needMmap = new boolean[n], dirty = new boolean[n];
        ByteBuffer[] bufs = new ByteBuffer[n];
        for (int i = 0; i < n; i++) {
            long p = pageStart + i * pageSize, s0 = Math.max(patchAddr, p), s1 = Math.min(patchEnd, p + pageSize);
            int off = (int) (s0 - patchAddr), len = (int) (s1 - s0);
            byte[] orig = Arrays.copyOfRange(hit.site.blockOrig, off, off + len);
            byte[] patch = Arrays.copyOfRange(hit.site.blockPatch, off, off + len);
            if (anonPages.contains(p)) {
                addrs[i] = s0; backups[i] = orig; writes[i] = patch;
            } else {
                byte[] backup = readBytes(access, p, (int) pageSize);
                int rel = (int) (s0 - p);
                if (!regionEquals(backup, rel, orig)) return "page-block-mismatch";
                byte[] patched = backup.clone();
                System.arraycopy(patch, 0, patched, rel, len);
                addrs[i] = p; backups[i] = backup; writes[i] = patched; needMmap[i] = true;
            }
        }
        // 先处理需 mmap 的页，避免 SELinux 拒绝时误动同页已映射的匿名切片。
        int[] order = n == 2 ? (needMmap[1] && !needMmap[0] ? new int[]{1, 0} : new int[]{0, 1}) : new int[]{0};
        boolean anyDirty = false;
        try {
            for (int idx : order) {
                if (needMmap[idx]) {
                    long mapped = Os.mmap(addrs[idx], pageSize, OsConstants.PROT_READ | OsConstants.PROT_WRITE,
                            OsConstants.MAP_PRIVATE | OsConstants.MAP_ANONYMOUS | OsConstants.MAP_FIXED,
                            new FileDescriptor(), 0L);
                    if (mapped != addrs[idx]) {
                        return restoreAll(dirty, bufs, addrs, backups, access) ? "mmap-addr-mismatch" : "mmap-addr-restore-failed";
                    }
                    anonPages.add(addrs[idx]);
                    dirty[idx] = anyDirty = true;
                }
                bufs[idx] = access.wrap(addrs[idx], writes[idx].length, false);
                dirty[idx] = anyDirty = true;
                bufs[idx].put(writes[idx], 0, writes[idx].length);
            }
            if (Arrays.equals(readBytes(access, hitAddr, hit.site.patched.length), hit.site.patched)) return "mmap";
            return restoreAll(dirty, bufs, addrs, backups, access) ? "mmap-verify-failed" : "mmap-verify-restore-failed";
        } catch (Throwable t) {
            return "mmap-" + reasonClass(t) + (!anyDirty ? "" : (restoreAll(dirty, bufs, addrs, backups, access) ? "-restored" : "-restore-failed"));
        }
    }

    private static boolean restoreAll(boolean[] dirty, ByteBuffer[] bufs, long[] addrs, byte[][] backups, DirectBufferAccess access) {
        boolean allOk = true;
        for (int i = dirty.length - 1; i >= 0; i--) if (dirty[i] && !tryRestore(bufs[i], access, addrs[i], backups[i])) allOk = false;
        return allOk;
    }

    private static boolean tryRestore(ByteBuffer existing, DirectBufferAccess access, long addr, byte[] backup) {
        try {
            ByteBuffer target = existing != null ? existing : access.wrap(addr, backup.length, false);
            target.clear();
            target.put(backup, 0, backup.length);
            return Arrays.equals(readBytes(access, addr, backup.length), backup);
        } catch (Throwable ignored) { return false; }
    }

    private static byte[] readBytes(DirectBufferAccess access, long addr, int len) throws Throwable {
        byte[] data = new byte[len];
        access.wrap(addr, len, true).get(data, 0, len);
        return data;
    }

    static byte[] applyPatch(byte[] original) {
        if (original == null || original.length < PATCH_OFFSET + PATCH_BLOCK.length
                || !regionEquals(original, PATCH_OFFSET, ORIGINAL_BLOCK)) throw new IllegalArgumentException("patch target mismatch");
        byte[] copy = original.clone();
        System.arraycopy(PATCH_BLOCK, 0, copy, PATCH_OFFSET, PATCH_BLOCK.length);
        return copy;
    }

    private static boolean regionEquals(byte[] data, int offset, byte[] expected) {
        if (offset < 0 || offset + expected.length > data.length) return false;
        for (int i = 0; i < expected.length; i++) if (data[offset + i] != expected[i]) return false;
        return true;
    }

    private static byte[] hexToBytes(String hex) {
        byte[] bytes = new byte[hex.length() / 2];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) ((Character.digit(hex.charAt(i * 2), 16) << 4) | Character.digit(hex.charAt(i * 2 + 1), 16));
        }
        return bytes;
    }

    private static String reasonClass(Throwable t) {
        Throwable c = t;
        while (c instanceof InvocationTargetException && c.getCause() != null) c = c.getCause();
        String name = c.getClass().getSimpleName();
        return name.isEmpty() ? c.getClass().getName() : name;
    }

    // 优先 Android libcore 5 参构造 (capacity,address,fd,unmapper,isReadOnly)，回退 OpenJDK (long,int)。
    private static final class DirectBufferAccess {
        private final Constructor<?> ctor;
        private final boolean androidFiveArg;
        private DirectBufferAccess(Constructor<?> ctor, boolean androidFiveArg) { this.ctor = ctor; this.androidFiveArg = androidFiveArg; }
        private static DirectBufferAccess acquire() throws Throwable {
            Class<?> type = Class.forName("java.nio.DirectByteBuffer");
            try {
                Constructor<?> c = type.getDeclaredConstructor(int.class, long.class, FileDescriptor.class, Runnable.class, boolean.class);
                c.setAccessible(true);
                return new DirectBufferAccess(c, true);
            } catch (NoSuchMethodException ignored) {
                Constructor<?> c = type.getDeclaredConstructor(long.class, int.class);
                c.setAccessible(true);
                return new DirectBufferAccess(c, false);
            }
        }
        private ByteBuffer wrap(long address, int length, boolean readOnly) throws Throwable {
            try {
                return (ByteBuffer) (androidFiveArg
                        ? ctor.newInstance(length, address, null, null, readOnly) : ctor.newInstance(address, length));
            } catch (InvocationTargetException e) { throw e.getCause() == null ? e : e.getCause(); }
        }
    }
}
