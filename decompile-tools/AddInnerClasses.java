import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InnerClassNode;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Restores the InnerClasses attribute that the obfuscator stripped.
 *
 * ProGuard flattened `Outer$Inner` into a top level class.  That makes a decompiler
 * emit two unrelated classes, and the access that was legal inside one class (a
 * private constructor, a private field) is no longer legal Java.  Re-attaching the
 * attribute lets the decompiler print them nested again.
 *
 * Usage: java -cp asm.jar:asm-tree.jar AddInnerClasses.java <in.jar> <out.jar>
 */
public class AddInnerClasses {
    public static void main(String[] args) throws Exception {
        Path in = Paths.get(args[0]);
        Path out = Paths.get(args[1]);

        Set<String> names = new HashSet<>();
        try (ZipFile zf = new ZipFile(in.toFile())) {
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                String n = en.nextElement().getName();
                if (n.endsWith(".class")) names.add(n.substring(0, n.length() - 6));
            }
        }

        int fixed = 0;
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
                    if (cn.innerClasses == null) cn.innerClasses = new java.util.ArrayList<>();

                    // this class is a member of its outer class
                    int idx = cn.name.lastIndexOf('$');
                    if (idx > 0) {
                        String outer = cn.name.substring(0, idx);
                        String simple = cn.name.substring(idx + 1);
                        if (names.contains(outer) && !simple.isEmpty()) {
                            boolean anon = simple.chars().allMatch(Character::isDigit);
                            int access = cn.access & ~(Opcodes.ACC_SUPER | Opcodes.ACC_INTERFACE
                                    | Opcodes.ACC_ABSTRACT | Opcodes.ACC_SYNTHETIC);
                            // STATIC for a member class lives only in the InnerClasses attribute
                            // that the obfuscator removed.  Infer it: records, enums, interfaces
                            // and classes without an outer-instance field are static.
                            boolean hasOuter = false;
                            for (org.objectweb.asm.tree.FieldNode f : cn.fields) {
                                if (f.name.startsWith("this$")) hasOuter = true;
                            }
                            if (!hasOuter || (cn.access & Opcodes.ACC_ENUM) != 0
                                    || "java/lang/Record".equals(cn.superName)) {
                                access |= Opcodes.ACC_STATIC;
                            }
                            if ((cn.access & Opcodes.ACC_INTERFACE) != 0) access |= Opcodes.ACC_INTERFACE;
                            InnerClassNode entry = new InnerClassNode(cn.name, outer,
                                    anon ? null : simple, access);
                            if (cn.innerClasses.stream().noneMatch(x -> x.name.equals(cn.name))) {
                                cn.innerClasses.add(entry);
                                fixed++;
                            }
                        }
                    }
                    // this class has member classes
                    for (String n : names) {
                        if (n.length() > cn.name.length() + 1 && n.startsWith(cn.name + "$")
                                && n.indexOf('$', cn.name.length() + 1) < 0) {
                            String simple = n.substring(cn.name.length() + 1);
                            if (simple.isEmpty()) continue;
                            boolean anon = simple.chars().allMatch(Character::isDigit);
                            if (cn.innerClasses.stream().noneMatch(x -> x.name.equals(n))) {
                                cn.innerClasses.add(new InnerClassNode(n, cn.name,
                                        anon ? null : simple, 0));
                            }
                        }
                    }

                    ClassWriter cw = new ClassWriter(0);
                    cn.accept(cw);
                    data = cw.toByteArray();
                }
                ZipEntry ne = new ZipEntry(e.getName());
                ne.setTime(e.getTime());
                zo.putNextEntry(ne);
                zo.write(data);
                zo.closeEntry();
            }
        }
        System.out.println("inner class entries added: " + fixed);
    }
}
