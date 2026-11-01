import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.ParameterNode;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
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
 * Adds MethodParameters attributes recovered from the reference decompilation, so
 * that the decompiler can print real parameter names instead of var1, var2, ...
 *
 * parammap.tsv lines: owner \t methodName \t descriptor \t name1|name2|...
 *
 * Usage: java -cp asm.jar:asm-tree.jar AddParams.java <in.jar> <out.jar> <parammap.tsv>
 */
public class AddParams {
    public static void main(String[] args) throws Exception {
        Path in = Paths.get(args[0]);
        Path out = Paths.get(args[1]);

        Map<String, String[]> params = new HashMap<>();
        for (String line : Files.readAllLines(Paths.get(args[2]), StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] p = line.split("\t");
            if (p.length < 4) continue;
            String[] names = p[3].split("\\|", -1);
            if (names.length == 0 || names[0].isEmpty()) continue;
            params.put(p[0] + "." + p[1] + p[2], names);
        }
        System.out.println("parameter sets loaded: " + params.size());

        int applied = 0, skipped = 0;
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
                    java.util.Set<String> fieldNames = new java.util.HashSet<>();
                    for (org.objectweb.asm.tree.FieldNode f : cn.fields) fieldNames.add(f.name);
                    for (MethodNode m : cn.methods) {
                        String[] names = params.get(cn.name + "." + m.name + m.desc);
                        if (names == null) continue;
                        int argc = Type.getArgumentTypes(m.desc).length;
                        if (argc != names.length || argc == 0) {
                            if (argc != names.length) skipped++;
                            continue;
                        }
                        // a parameter named like a field makes the decompiler rename the
                        // local (cancel -> cancelx) while keeping the injected parameter
                        // name, which produces source that does not compile
                        boolean clashes = false;
                        for (String n : names) if (fieldNames.contains(n)) clashes = true;
                        if (clashes) { skipped++; continue; }
                        List<ParameterNode> list = new ArrayList<>(argc);
                        for (String n : names) list.add(new ParameterNode(n, 0));
                        m.parameters = list;
                        applied++;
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
        System.out.println("methods given parameter names: " + applied
                + " (arity mismatches skipped: " + skipped + ")");
    }
}
