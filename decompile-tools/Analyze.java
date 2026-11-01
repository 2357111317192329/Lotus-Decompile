import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

import java.io.InputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Dumps a structural report of every class in a jar as JSON.
 * Usage: java -cp asm.jar:asm-tree.jar Analyze.java <input.jar> <output.json>
 */
public class Analyze {
    public static void main(String[] args) throws Exception {
        Path jar = Paths.get(args[0]);
        PrintWriter out = new PrintWriter(args[1], StandardCharsets.UTF_8);
        out.println("[");
        boolean first = true;
        try (ZipFile zf = new ZipFile(jar.toFile())) {
            List<ZipEntry> entries = new ArrayList<>();
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                if (e.getName().endsWith(".class")) entries.add(e);
            }
            entries.sort(Comparator.comparing(ZipEntry::getName));
            for (ZipEntry e : entries) {
                ClassNode cn = new ClassNode();
                try (InputStream in = zf.getInputStream(e)) {
                    new ClassReader(in).accept(cn, ClassReader.SKIP_FRAMES);
                }
                if (!first) out.println(",");
                first = false;
                out.print(dump(cn));
            }
        }
        out.println();
        out.println("]");
        out.close();
    }

    static String dump(ClassNode cn) {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        kv(sb, "name", cn.name); sb.append(",");
        kv(sb, "source", cn.sourceFile); sb.append(",");
        kv(sb, "super", cn.superName); sb.append(",");
        kv(sb, "kind", kind(cn)); sb.append(",");
        kv(sb, "version", String.valueOf(cn.version)); sb.append(",");

        sb.append("\"access\":").append(cn.access).append(",");

        sb.append("\"interfaces\":[");
        for (int i = 0; i < cn.interfaces.size(); i++) {
            if (i > 0) sb.append(",");
            q(sb, cn.interfaces.get(i));
        }
        sb.append("],");

        sb.append("\"fields\":[");
        for (int i = 0; i < cn.fields.size(); i++) {
            FieldNode f = cn.fields.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"name\":");
            q(sb, f.name);
            sb.append(",\"desc\":");
            q(sb, f.desc);
            sb.append(",\"access\":").append(f.access);
            sb.append(",\"sig\":");
            q(sb, f.signature);
            sb.append("}");
        }
        sb.append("],");

        sb.append("\"methods\":[");
        for (int i = 0; i < cn.methods.size(); i++) {
            MethodNode m = cn.methods.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"name\":");
            q(sb, m.name);
            sb.append(",\"desc\":");
            q(sb, m.desc);
            sb.append(",\"access\":").append(m.access);
            sb.append(",\"sig\":");
            q(sb, m.signature);
            sb.append(",\"exceptions\":[");
            for (int j = 0; j < m.exceptions.size(); j++) {
                if (j > 0) sb.append(",");
                q(sb, m.exceptions.get(j));
            }
            sb.append("]}");
        }
        sb.append("],");

        sb.append("\"record\":[");
        if (cn.recordComponents != null) {
            for (int i = 0; i < cn.recordComponents.size(); i++) {
                RecordComponentNode rc = cn.recordComponents.get(i);
                if (i > 0) sb.append(",");
                sb.append("{\"name\":");
                q(sb, rc.name);
                sb.append(",\"desc\":");
                q(sb, rc.descriptor);
                sb.append("}");
            }
        }
        sb.append("],");

        // string constants referenced anywhere in the class body
        List<String> strings = new ArrayList<>();
        for (MethodNode m : cn.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof LdcInsnNode) {
                    Object cst = ((LdcInsnNode) insn).cst;
                    if (cst instanceof String) {
                        String s = (String) cst;
                        if (!strings.contains(s) && strings.size() < 400) strings.add(s);
                    }
                }
            }
        }
        sb.append("\"strings\":[");
        for (int i = 0; i < strings.size(); i++) {
            if (i > 0) sb.append(",");
            q(sb, strings.get(i));
        }
        sb.append("],");

        // signatures of all referenced types/members, used to locate library dependencies
        List<String> refs = new ArrayList<>();
        for (FieldNode f : cn.fields) {
            if (f.desc.startsWith("L") || f.desc.startsWith("[")) addType(refs, Type.getType(f.desc));
        }
        for (MethodNode m : cn.methods) {
            for (Type t : Type.getArgumentTypes(m.desc)) addType(refs, t);
            addType(refs, Type.getReturnType(m.desc));
            if (m.instructions == null) continue;
            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode) {
                    MethodInsnNode mi = (MethodInsnNode) insn;
                    refs.add("M:" + mi.owner + "." + mi.name + mi.desc);
                } else if (insn instanceof FieldInsnNode) {
                    FieldInsnNode fi = (FieldInsnNode) insn;
                    refs.add("F:" + fi.owner + "." + fi.name + ":" + fi.desc);
                } else if (insn instanceof TypeInsnNode) {
                    refs.add("T:" + ((TypeInsnNode) insn).desc);
                }
            }
        }
        sb.append("\"refs\":[");
        for (int i = 0; i < refs.size(); i++) {
            if (i > 0) sb.append(",");
            q(sb, refs.get(i));
        }
        sb.append("],");

        // field -> setting name, recovered from fluent .name("...") builder calls
        Map<String, String> settingNames = new LinkedHashMap<>();
        for (MethodNode m : cn.methods) {
            if (!"<init>".equals(m.name) || m.instructions == null) continue;
            String pending = null;
            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode) {
                    MethodInsnNode mi = (MethodInsnNode) insn;
                    if ("name".equals(mi.name) && mi.desc.startsWith("(Ljava/lang/String;)")) {
                        AbstractInsnNode p = insn.getPrevious();
                        while (p != null && !(p instanceof LdcInsnNode)) p = p.getPrevious();
                        if (p != null && ((LdcInsnNode) p).cst instanceof String) pending = (String) ((LdcInsnNode) p).cst;
                    }
                } else if (insn instanceof FieldInsnNode && pending != null) {
                    FieldInsnNode fi = (FieldInsnNode) insn;
                    if (fi.getOpcode() == Opcodes.PUTFIELD || fi.getOpcode() == Opcodes.PUTSTATIC) {
                        settingNames.put(fi.name, pending);
                        pending = null;
                    }
                }
            }
        }
        sb.append("\"settingNames\":{");
        boolean f1 = true;
        for (Map.Entry<String, String> e : settingNames.entrySet()) {
            if (!f1) sb.append(",");
            f1 = false;
            q(sb, e.getKey());
            sb.append(":");
            q(sb, e.getValue());
        }
        sb.append("},");

        // enum constant field -> original constant name, recovered from <clinit>
        Map<String, String> enumConsts = new LinkedHashMap<>();
        if ((cn.access & Opcodes.ACC_ENUM) != 0) {
            for (MethodNode m : cn.methods) {
                if (!"<clinit>".equals(m.name) || m.instructions == null) continue;
                boolean pendingNew = false;
                String pendingName = null;
                for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                    if (insn instanceof TypeInsnNode && insn.getOpcode() == Opcodes.NEW
                            && ((TypeInsnNode) insn).desc.equals(cn.name)) {
                        pendingNew = true;
                        pendingName = null;
                    } else if (pendingNew && insn instanceof LdcInsnNode
                            && ((LdcInsnNode) insn).cst instanceof String && pendingName == null) {
                        pendingName = (String) ((LdcInsnNode) insn).cst;
                    } else if (pendingNew && insn instanceof FieldInsnNode
                            && insn.getOpcode() == Opcodes.PUTSTATIC && pendingName != null) {
                        enumConsts.put(((FieldInsnNode) insn).name, pendingName);
                        pendingNew = false;
                        pendingName = null;
                    } else if (insn instanceof MethodInsnNode && pendingNew
                            && "<init>".equals(((MethodInsnNode) insn).name)) {
                        // keep pendingName, the putstatic follows
                    }
                }
            }
        }
        sb.append("\"enumConstants\":{");
        f1 = true;
        for (Map.Entry<String, String> e : enumConsts.entrySet()) {
            if (!f1) sb.append(",");
            f1 = false;
            q(sb, e.getKey());
            sb.append(":");
            q(sb, e.getValue());
        }
        sb.append("},");

        // record component names survive in the ObjectMethods bootstrap recipe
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
        sb.append("\"recordRecipe\":");
        q(sb, recipe);
        sb.append(",");

        // record accessor method -> backing field, so both can be renamed together
        Map<String, String> accessors = new LinkedHashMap<>();
        if ("record".equals(kind(cn))) {
            for (MethodNode m : cn.methods) {
                if (m.instructions == null || !m.desc.startsWith("()") || "()V".equals(m.desc)) continue;
                if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC)) != 0) continue;
                if ("toString".equals(m.name) || "hashCode".equals(m.name) || "equals".equals(m.name)) continue;
                AbstractInsnNode a = m.instructions.getFirst();
                while (a != null && (a instanceof LabelNode || a instanceof LineNumberNode)) a = a.getNext();
                if (a == null || a.getOpcode() != Opcodes.ALOAD) continue;
                AbstractInsnNode b = a.getNext();
                if (b == null || b.getOpcode() != Opcodes.GETFIELD) continue;
                accessors.put(m.name + m.desc, ((FieldInsnNode) b).name);
            }
        }
        sb.append("\"recordAccessors\":{");
        f1 = true;
        for (Map.Entry<String, String> e : accessors.entrySet()) {
            if (!f1) sb.append(",");
            f1 = false;
            q(sb, e.getKey());
            sb.append(":");
            q(sb, e.getValue());
        }
        sb.append("}");

        sb.append("}");
        return sb.toString();
    }

    static void addType(List<String> refs, Type t) {
        while (t.getSort() == Type.ARRAY) t = t.getElementType();
        if (t.getSort() == Type.OBJECT) refs.add("C:" + t.getInternalName());
    }

    static String kind(ClassNode cn) {
        if ((cn.access & Opcodes.ACC_ANNOTATION) != 0) return "annotation";
        if ((cn.access & Opcodes.ACC_INTERFACE) != 0) return "interface";
        if ((cn.access & Opcodes.ACC_ENUM) != 0) return "enum";
        if (cn.recordComponents != null || "java/lang/Record".equals(cn.superName)) return "record";
        return "class";
    }

    static void kv(StringBuilder sb, String k, String v) {
        q(sb, k);
        sb.append(":");
        q(sb, v);
    }

    static void q(StringBuilder sb, String s) {
        if (s == null) {
            sb.append("null");
            return;
        }
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        sb.append('"');
    }
}
