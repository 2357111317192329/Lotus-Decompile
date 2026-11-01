import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

import java.io.OutputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Replaces Obfuscation.a("cipher", key) call sites with the decrypted literal,
 * so that later decompilation shows the real strings.
 *
 * Usage: java -cp asm.jar:asm-tree.jar DecryptJar.java <in.jar> <out.jar> <strings.tsv>
 */
public class DecryptJar {
    static final String OWNER = "com/xiaohe66/mc/meteor/lotus/b";
    static final String DESC = "(Ljava/lang/String;I)Ljava/lang/String;";

    public static void main(String[] args) throws Exception {
        Path in = Paths.get(args[0]);
        Path out = Paths.get(args[1]);
        PrintWriter rep = new PrintWriter(args[2], StandardCharsets.UTF_8);
        rep.println("class\tplaintext");

        Map<String, Set<String>> perClass = new LinkedHashMap<>();
        List<String> unresolved = new ArrayList<>();

        try (ZipFile zf = new ZipFile(in.toFile());
             ZipOutputStream zo = new ZipOutputStream(Files.newOutputStream(out))) {
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                byte[] data;
                try (java.io.InputStream is = zf.getInputStream(e)) {
                    data = is.readAllBytes();
                }
                if (e.getName().endsWith(".class")) {
                    ClassNode cn = new ClassNode();
                    new ClassReader(data).accept(cn, 0);
                    int n = process(cn, perClass, unresolved);
                    ClassWriter cw = new ClassWriter(0);
                    cn.accept(cw);
                    data = cw.toByteArray();
                    if (n == 0) { /* still rewrite: harmless */ }
                }
                ZipEntry ne = new ZipEntry(e.getName());
                ne.setTime(e.getTime());
                zo.putNextEntry(ne);
                zo.write(data);
                zo.closeEntry();
            }
        }

        for (Map.Entry<String, Set<String>> e : perClass.entrySet()) {
            for (String s : e.getValue()) {
                rep.println(e.getKey() + "\t" + s.replace("\t", "\\t").replace("\n", "\\n"));
            }
        }
        rep.close();
        System.out.println("classes with decrypted strings: " + perClass.size());
        int total = perClass.values().stream().mapToInt(Set::size).sum();
        System.out.println("distinct plaintexts: " + total);
        if (!unresolved.isEmpty()) {
            System.out.println("UNRESOLVED call sites: " + unresolved.size());
            for (String u : unresolved.subList(0, Math.min(20, unresolved.size()))) System.out.println("  " + u);
        }
    }

    static int process(ClassNode cn, Map<String, Set<String>> perClass, List<String> unresolved) {
        int count = 0;
        for (MethodNode m : cn.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; ) {
                AbstractInsnNode next = insn.getNext();
                if (insn instanceof MethodInsnNode) {
                    MethodInsnNode mi = (MethodInsnNode) insn;
                    if (mi.getOpcode() == Opcodes.INVOKESTATIC && OWNER.equals(mi.owner)
                            && "a".equals(mi.name) && DESC.equals(mi.desc)) {
                        AbstractInsnNode ki = prevReal(insn);
                        AbstractInsnNode si = ki == null ? null : prevReal(ki);
                        String cipher = strConst(si);
                        Integer key = intConst(ki);
                        if (cipher != null && key != null) {
                            String plain = decrypt(cipher, key);
                            m.instructions.remove(ki);
                            m.instructions.remove(si);
                            m.instructions.set(insn, new LdcInsnNode(plain));
                            perClass.computeIfAbsent(cn.name, k -> new LinkedHashSet<>()).add(plain);
                            count++;
                        } else {
                            unresolved.add(cn.name + "." + m.name + m.desc);
                        }
                    }
                }
                insn = next;
            }
        }
        return count;
    }

    static AbstractInsnNode prevReal(AbstractInsnNode n) {
        AbstractInsnNode p = n == null ? null : n.getPrevious();
        while (p != null && (p instanceof LabelNode || p instanceof LineNumberNode || p instanceof FrameNode)) {
            p = p.getPrevious();
        }
        return p;
    }

    static String strConst(AbstractInsnNode n) {
        if (n instanceof LdcInsnNode && ((LdcInsnNode) n).cst instanceof String) {
            return (String) ((LdcInsnNode) n).cst;
        }
        return null;
    }

    static Integer intConst(AbstractInsnNode n) {
        if (n instanceof InsnNode) {
            int op = n.getOpcode();
            if (op >= Opcodes.ICONST_M1 && op <= Opcodes.ICONST_5) return op - Opcodes.ICONST_0;
        }
        if (n instanceof IntInsnNode) return ((IntInsnNode) n).operand;
        if (n instanceof LdcInsnNode && ((LdcInsnNode) n).cst instanceof Integer) {
            return (Integer) ((LdcInsnNode) n).cst;
        }
        return null;
    }

    static String decrypt(String cipher, int key) {
        char[] cs = cipher.toCharArray();
        for (int i = 0; i < cs.length; i++) cs[i] = (char) (cs[i] ^ key);
        return new String(cs);
    }
}
