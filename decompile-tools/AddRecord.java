import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.RecordComponentNode;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Re-attaches the Record attribute that the obfuscator stripped.
 *
 * The component names survive inside the java.lang.runtime.ObjectMethods bootstrap of
 * the generated toString/hashCode/equals; the descriptor of each component is taken
 * from the corresponding instance field. Without this attribute a decompiler emits
 * "record X() { private final T a; ... }", which is not legal Java because a record may
 * not declare instance fields.
 *
 * Usage: java -cp asm.jar:asm-tree.jar AddRecord.java <in.jar> <out.jar>
 */
public class AddRecord {
    public static void main(String[] args) throws Exception {
        Path in = Paths.get(args[0]);
        Path out = Paths.get(args[1]);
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
                    if ("java/lang/Record".equals(cn.superName)) {
                        String recipe = null;
                        for (MethodNode m : cn.methods) {
                            if (m.instructions == null) continue;
                            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                                if (insn instanceof InvokeDynamicInsnNode) {
                                    InvokeDynamicInsnNode indy = (InvokeDynamicInsnNode) insn;
                                    if (indy.bsm != null && "java/lang/runtime/ObjectMethods".equals(indy.bsm.getOwner())
                                            && indy.bsmArgs.length > 1 && indy.bsmArgs[1] instanceof String) {
                                        recipe = (String) indy.bsmArgs[1];
                                    }
                                }
                            }
                        }
                        List<FieldNode> instance = new ArrayList<>();
                        for (FieldNode f : cn.fields) {
                            if ((f.access & Opcodes.ACC_STATIC) == 0) instance.add(f);
                        }
                        if (recipe != null && !instance.isEmpty()) {
                            String[] names = recipe.split(";");
                            if (names.length == instance.size()) {
                                List<RecordComponentNode> comps = new ArrayList<>(names.length);
                                for (int i = 0; i < names.length; i++) {
                                    comps.add(new RecordComponentNode(names[i], instance.get(i).desc, null));
                                }
                                cn.recordComponents = comps;
                                fixed++;
                            } else {
                                System.out.println("arity mismatch " + cn.name + " " + names.length + " vs " + instance.size());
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
        System.out.println("records given a Record attribute: " + fixed);
    }
}
