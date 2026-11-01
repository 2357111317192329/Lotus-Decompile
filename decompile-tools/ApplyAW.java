import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Applies a Fabric access widener to a jar.
 *
 * The mod's own Lotus.accesswidener makes some private Minecraft members
 * accessible at build time; Loom applies it before compiling.  Compiling the
 * decompiled sources against a plain Minecraft jar therefore produces errors
 * that do not exist in the real build, and "fixing" them changes the code.
 *
 * Usage: java ApplyAW.java <in.jar> <accesswidener> <out.jar>
 */
public class ApplyAW {
    public static void main(String[] args) throws Exception {
        Path in = Paths.get(args[0]);
        Path aw = Paths.get(args[1]);
        Path out = Paths.get(args[2]);

        List<String> classes = new ArrayList<>();
        Map<String, List<String[]>> fields = new HashMap<>();
        Map<String, List<String[]>> methods = new HashMap<>();

        for (String raw : Files.readAllLines(aw)) {
            String line = raw.split("#", 2)[0].trim();
            if (line.isEmpty()) continue;
            String[] p = line.split("\\s+");
            if (p.length < 3 || !p[0].equals("accessible")) continue;
            if (p[1].equals("class")) {
                classes.add(p[2]);
            } else if (p[1].equals("field") && p.length >= 5) {
                fields.computeIfAbsent(p[2], k -> new ArrayList<>()).add(new String[]{p[3], p[4]});
            } else if (p[1].equals("method") && p.length >= 5) {
                methods.computeIfAbsent(p[2], k -> new ArrayList<>()).add(new String[]{p[3], p[4]});
            }
        }
        System.out.println("accesswidener: " + classes.size() + " classes, "
                + fields.values().stream().mapToInt(List::size).sum() + " fields, "
                + methods.values().stream().mapToInt(List::size).sum() + " methods");

        int touched = 0;
        try (ZipFile zf = new ZipFile(in.toFile());
             ZipOutputStream zo = new ZipOutputStream(Files.newOutputStream(out))) {
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                byte[] data;
                try (InputStream is = zf.getInputStream(e)) {
                    data = is.readAllBytes();
                }
                if (e.getName().endsWith(".class")) {
                    ClassNode cn = new ClassNode();
                    new ClassReader(data).accept(cn, 0);
                    boolean changed = false;

                    if (classes.contains(cn.name)) {
                        cn.access |= Opcodes.ACC_PUBLIC;
                        cn.access &= ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED);
                        changed = true;
                    }
                    // a nested class's visibility is ALSO carried by the InnerClasses
                    // attribute; javac honours that entry, so it has to be widened in
                    // every class that mentions it (the outer class and the class itself)
                    for (org.objectweb.asm.tree.InnerClassNode ic : cn.innerClasses) {
                        if (classes.contains(ic.name)) {
                            ic.access |= Opcodes.ACC_PUBLIC;
                            ic.access &= ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED);
                            changed = true;
                        }
                    }
                    for (String[] f : fields.getOrDefault(cn.name, List.of())) {
                        for (FieldNode fn : cn.fields) {
                            if (fn.name.equals(f[0]) && fn.desc.equals(f[1])) {
                                fn.access |= Opcodes.ACC_PUBLIC;
                                fn.access &= ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED);
                                changed = true;
                            }
                        }
                    }
                    for (String[] m : methods.getOrDefault(cn.name, List.of())) {
                        for (MethodNode mn : cn.methods) {
                            if (mn.name.equals(m[0]) && mn.desc.equals(m[1])) {
                                mn.access |= Opcodes.ACC_PUBLIC;
                                mn.access &= ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED);
                                changed = true;
                            }
                        }
                    }
                    if (changed) {
                        touched++;
                        ClassWriter cw = new ClassWriter(0);
                        cn.accept(cw);
                        data = cw.toByteArray();
                    }
                }
                ZipEntry ne = new ZipEntry(e.getName());
                ne.setTime(e.getTime());
                zo.putNextEntry(ne);
                zo.write(data);
                zo.closeEntry();
            }
        }
        System.out.println("classes modified: " + touched);
    }
}
