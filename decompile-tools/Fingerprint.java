import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

import java.io.InputStream;
import java.nio.file.*;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Prints a canonical per-method fingerprint of a jar or class directory, so a
 * recompiled tree can be compared against the original bytecode.
 *
 * For every class and every non-synthetic method it records the operations that
 * actually decide behaviour: invoked methods, field accesses and constants.
 * Type arguments are erased in bytecode, so a generics-only source change is
 * invisible here - which is exactly what makes this a semantic comparison.
 *
 * Usage: java Fingerprint.java <jar-or-dir>
 */
public class Fingerprint {

    static boolean synthetic(int access) {
        return (access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0;
    }

    static String cls(String internal) {
        return internal == null ? "" : internal.replace('/', '.');
    }

    public static void main(String[] args) throws Exception {
        Path root = Paths.get(args[0]);
        List<String> entries = new ArrayList<>();   // "name" -> internal name
        Map<String, byte[]> data = new LinkedHashMap<>();

        if (Files.isDirectory(root)) {
            Files.walk(root).filter(p -> p.toString().endsWith(".class")).forEach(p -> {
                try {
                    String rel = root.relativize(p).toString();
                    String internal = rel.substring(0, rel.length() - 6);
                    entries.add(internal);
                    data.put(internal, Files.readAllBytes(p));
                } catch (Exception e) { throw new RuntimeException(e); }
            });
        } else {
            try (ZipFile zf = new ZipFile(root.toFile())) {
                Enumeration<? extends ZipEntry> en = zf.entries();
                while (en.hasMoreElements()) {
                    ZipEntry e = en.nextElement();
                    if (!e.getName().endsWith(".class")) continue;
                    String internal = e.getName().substring(0, e.getName().length() - 6);
                    entries.add(internal);
                    try (InputStream is = zf.getInputStream(e)) { data.put(internal, is.readAllBytes()); }
                }
            }
        }
        Collections.sort(entries);

        for (String internal : entries) {
            ClassNode cn = new ClassNode();
            new ClassReader(data.get(internal)).accept(cn, 0);

            // class level aggregates
            TreeSet<String> inv = new TreeSet<>(), fld = new TreeSet<>(), str = new TreeSet<>();
            StringBuilder perMethod = new StringBuilder();

            for (MethodNode m : cn.methods) {
                if (synthetic(m.access) || m.name.startsWith("lambda$") || m.name.startsWith("access$")) continue;
                TreeSet<String> mi = new TreeSet<>(), mf = new TreeSet<>(), ms = new TreeSet<>();
                for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                    if (insn instanceof MethodInsnNode) {
                        MethodInsnNode n = (MethodInsnNode) insn;
                        String s = cls(n.owner) + "." + n.name;
                        mi.add(s); inv.add(s);
                    } else if (insn instanceof FieldInsnNode) {
                        FieldInsnNode n = (FieldInsnNode) insn;
                        String s = cls(n.owner) + "." + n.name;
                        mf.add(s); fld.add(s);
                    } else if (insn instanceof LdcInsnNode) {
                        Object c = ((LdcInsnNode) insn).cst;
                        if (c instanceof String) { ms.add("S:" + c); str.add("S:" + c); }
                        else ms.add("C:" + c);
                    } else if (insn instanceof IntInsnNode) {
                        ms.add("C:" + ((IntInsnNode) insn).operand);
                    } else if (insn instanceof InsnNode) {
                        int op = insn.getOpcode();
                        if (op >= Opcodes.ICONST_M1 && op <= Opcodes.ICONST_5) ms.add("C:" + (op - Opcodes.ICONST_0));
                    }
                }
                perMethod.append("  ").append(m.name).append(m.desc).append('\n');
                perMethod.append("    inv:").append(mi).append('\n');
                perMethod.append("    fld:").append(mf).append('\n');
                perMethod.append("    cst:").append(ms).append('\n');
            }

            System.out.println("=== " + cls(internal));
            System.out.println("  ALL inv:" + inv);
            System.out.println("  ALL fld:" + fld);
            System.out.println("  ALL str:" + str);
            System.out.print(perMethod);
        }
    }
}
