import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Applies a class/member rename map to a jar.
 *
 * class map lines:  old/internal/Name<TAB>new/internal/Name
 * member map lines: owner/internal/Name<TAB>memberName<TAB>descriptor<TAB>newName
 *                   (descriptor may be "*" to match any)
 *
 * Usage: java -cp asm.jar:asm-tree.jar:asm-commons.jar RemapJar.java <in.jar> <out.jar> <classmap.tsv> [membermap.tsv]
 */
public class RemapJar {
    public static void main(String[] args) throws Exception {
        Path in = Paths.get(args[0]);
        Path out = Paths.get(args[1]);

        final Map<String, String> classes = new HashMap<>();
        for (String line : Files.readAllLines(Paths.get(args[2]), StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] p = line.split("\t");
            classes.put(p[0].trim(), p[1].trim());
        }

        final Map<String, String> fields = new HashMap<>();
        final Map<String, String> methods = new HashMap<>();
        if (args.length > 3) {
            for (String line : Files.readAllLines(Paths.get(args[3]), StandardCharsets.UTF_8)) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] p = line.split("\t");
                if (p.length < 5) continue;
                String owner = p[0].trim();
                String kind = p[1].trim();
                String name = p[2].trim();
                String desc = p[3].trim();
                String target = p[4].trim();
                if ("f".equals(kind)) fields.put(owner + "." + name + desc, target);
                else if ("m".equals(kind)) methods.put(owner + "." + name + desc, target);
            }
        }

        // class hierarchy and member declarations, needed to resolve inherited references
        final Map<String, String> supers = new HashMap<>();
        final Map<String, List<String>> interfaces = new HashMap<>();
        final Map<String, Set<String>> declared = new HashMap<>();
        try (ZipFile zf0 = new ZipFile(in.toFile())) {
            Enumeration<? extends ZipEntry> en0 = zf0.entries();
            while (en0.hasMoreElements()) {
                ZipEntry e = en0.nextElement();
                if (!e.getName().endsWith(".class")) continue;
                byte[] data;
                try (InputStream is = zf0.getInputStream(e)) { data = is.readAllBytes(); }
                ClassReader cr = new ClassReader(data);
                Set<String> members = new HashSet<>();
                cr.accept(new org.objectweb.asm.ClassVisitor(org.objectweb.asm.Opcodes.ASM9) {
                    @Override
                    public org.objectweb.asm.FieldVisitor visitField(int access, String name, String desc,
                                                                     String signature, Object value) {
                        members.add(name + desc);
                        return null;
                    }

                    @Override
                    public org.objectweb.asm.MethodVisitor visitMethod(int access, String name, String desc,
                                                                       String signature, String[] exceptions) {
                        members.add(name + desc);
                        return null;
                    }
                }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                supers.put(cr.getClassName(), cr.getSuperName());
                interfaces.put(cr.getClassName(), List.of(cr.getInterfaces()));
                declared.put(cr.getClassName(), members);
            }
        }

        Remapper remapper = new Remapper() {
            @Override
            public String map(String internalName) {
                String n = classes.get(internalName);
                return n != null ? n : internalName;
            }

            @Override
            public String mapFieldName(String owner, String name, String descriptor) {
                return lookup(fields, owner, name, descriptor);
            }

            @Override
            public String mapMethodName(String owner, String name, String descriptor) {
                return lookup(methods, owner, name, descriptor);
            }

            private String lookup(Map<String, String> table, String owner, String name, String descriptor) {
                // Bytecode call sites name the *static* receiver type, which is often a
                // subclass of the class that actually declares the member.  Walk up the
                // hierarchy until a class that declares the member is reached; only the
                // declaring class decides the new name.
                String key = name + descriptor;
                Deque<String> queue = new ArrayDeque<>();
                Set<String> seen = new HashSet<>();
                queue.add(owner);
                while (!queue.isEmpty()) {
                    String c = queue.poll();
                    if (c == null || !seen.add(c)) continue;
                    boolean declaredHere = declared.getOrDefault(c, Set.of()).contains(key);
                    String n = table.get(c + "." + name + descriptor);
                    if (n == null) n = table.get(c + "." + name + "*");
                    if (System.getenv("REMAP_DEBUG") != null && "d".equals(name) && descriptor.contains("Predicate")) {
                        System.err.println("DBG owner=" + owner + " class=" + c + " declared=" + declaredHere
                                + " found=" + n + " supers=" + supers.get(c));
                    }
                    if (declaredHere) return n != null ? n : name;
                    if (n != null) return n;
                    String s = supers.get(c);
                    if (s != null) queue.add(s);
                    for (String i : interfaces.getOrDefault(c, List.of())) queue.add(i);
                }
                return name;
            }
        };

        int renamed = 0;
        try (ZipFile zf = new ZipFile(in.toFile());
             ZipOutputStream zo = new ZipOutputStream(Files.newOutputStream(out))) {
            List<ZipEntry> entries = new ArrayList<>();
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) entries.add(en.nextElement());

            // pass 1: rewrite class files
            for (ZipEntry e : entries) {
                byte[] data;
                try (InputStream is = zf.getInputStream(e)) { data = is.readAllBytes(); }
                String name = e.getName();
                if (name.endsWith(".class")) {
                    ClassReader cr = new ClassReader(data);
                    ClassWriter cw = new ClassWriter(0);
                    cr.accept(new ClassRemapper(cw, remapper), 0);
                    data = cw.toByteArray();
                    String oldInternal = name.substring(0, name.length() - 6);
                    String newInternal = classes.getOrDefault(oldInternal, oldInternal);
                    if (!newInternal.equals(oldInternal)) renamed++;
                    name = newInternal + ".class";
                    // class files must live in the same package as the class they define
                    if (!newInternal.startsWith("com/xiaohe66/mc/meteor/lotus/")
                            && newInternal.indexOf('/') < 0) {
                        // default package: nothing to do
                    }
                } else if (name.equals("Lotus.mixins.json") || name.equals("fabric.mod.json")) {
                    String text = new String(data, StandardCharsets.UTF_8);
                    for (Map.Entry<String, String> me : classes.entrySet()) {
                        text = text.replace(me.getKey(), me.getValue());
                    }
                    data = text.getBytes(StandardCharsets.UTF_8);
                }
                ZipEntry ne = new ZipEntry(name);
                ne.setTime(e.getTime());
                zo.putNextEntry(ne);
                zo.write(data);
                zo.closeEntry();
            }
        }
        System.out.println("class files renamed: " + renamed);
        System.out.println("member renames loaded: fields=" + fields.size() + " methods=" + methods.size());
    }
}
